package cocktailbar;   // 이 파일이 cocktailbar 패키지에 속한다는 선언

import java.io.*;   // File, IOException 같은 파일 클래스
import java.util.ArrayList;   // 목록(ArrayList)
import java.util.EnumMap;   // 열거형 키 맵(EnumMap)
import java.util.EnumSet;   // 열거형 집합(EnumSet)
import java.util.Random;   // 무작위 수(Random)

// ===================================================================
//  게임 진행 정보 (돈, 날짜, 평판, 재고, 해금, 업그레이드, 호감도) + 저장/불러오기
// ===================================================================
//  - 저장은 17장 파일 입출력으로 한다 : 프로젝트 폴더의 cocktailbar_save.txt
//  - 하루 영업이 끝날 때마다 자동 저장된다.
//
//  ┌──────────────── 계산식 한눈에 보기 ────────────────┐
//  │ 가격배율 = 1.45^(메뉴고급화 레벨) × (1 + 0.1 × (해금한 기본 술 수 - 1))      │
//  │ 만족 : 기본가격 × 가격배율 × (0.5 + 0.2 × 평판) × (1 + 0.1 × 팁 레벨) × 변칙보너스 │
//  │ 보통 : 기본가격 × 가격배율 × 0.6                                             │
//  │ 불만 / 시간초과 : 0원                                                        │
//  │ 평판 = (만족 5점, 보통 3점, 불만 1점) 의 전체 평균 (시작할 때 3점 하나)        │
//  │ 공과금 = max(3,000, 매출 × 10%) + 다시만들기 횟수 × 평균메뉴가격 × 0.5        │
//  │          -> 수도세 30%, 전기세 30%, 부가세 40% 로 나눠서 표시                 │
//  └─────────────────────────────────────────────────────┘
public class GameData   // 게임의 모든 상태와 계산 규칙을 담는 클래스
{
	public static final long GOAL = 1_000_000_000L;   // 엔딩 A 조건 : 10억
	public static final int HEROINE_LAST_DAY = 70;    // 엔딩 B 조건 : 70일차 안에 호감도 100
	public static final int MAX_AFFECTION = 100;   // 호감도 최대값
	public static final int MAKE_TIME = 30;           // 술 만드는 제한 시간 (초)
	public static final long RECIPE_BOOK_PRICE = 100_000;   // 레시피 북 가격
	private static final File SAVE_FILE = new File( "cocktailbar_save.txt" );   // 저장 파일 (게임을 실행한 폴더에 생김)

	// ---------- 저장되는 값 ----------
	public String playerName = "나";        // 주인공 이름 (프롤로그 뒤에 입력)
	public String shopName = "BAR";         // 가게 이름 (바 간판에 새겨진다)
	public int day = 1;                     // 오늘이 몇 일차인가
	public long money = 50000;              // 가진 돈 (시작 5만 원)
	private double ratingSum = 3.0;         // 평판 계산용 : 점수 합계 (처음엔 3점짜리 하나로 시작)
	private int ratingCount = 1;            //              점수 개수
	public boolean recipeBook = false;      // 레시피 북을 샀는가 (사야 다른 술을 해금할 수 있다)
	public final EnumSet<Ingredient> unlocked = EnumSet.of( Ingredient.RUM );   // 해금한 기본 술 (처음엔 럼만)
	public final EnumMap<Ingredient, Integer> stock = new EnumMap<>( Ingredient.class );   // 재료별 재고 개수
	public final EnumMap<Upgrade, Integer> levels = new EnumMap<>( Upgrade.class );   // 업그레이드별 레벨
	public int affection = 0;               // 여주인공 호감도 (0~100)
	public int heroineVisit = 0;            // 여주인공이 몇 번 왔는가 (0~10)
	public int nextHeroineDay = 3;          // 여주인공이 다음에 오는 날 (처음은 3일차 고정)
	public boolean heroineGone = false;     // 마지막 방문이 끝나서 더 이상 오지 않음
	public Recipe heroineFirst = null;      // 여주인공에게 처음 준 칵테일 (이야기에서 다시 찾음)
	public Recipe heroineLast = null;       // 여주인공에게 마지막으로 준 칵테일

	// ---------- 오늘 하루 기록 (저장하지 않음) ----------
	public long todayEarn;   // 오늘 번 돈
	public int todayGood, todayNormal, todayBad;   // 오늘 만족 / 보통 / 불만 개수
	public int todayRemakes;                // 오늘 "다시 만들기 / 비우기" 한 횟수 -> 공과금이 오른다
	public long billWater, billPower, billTax;   // 마지막 결산 때 낸 공과금
	public String newMenuNote = "";         // 다음 날 아침에 보여 줄 "새 메뉴" 안내

	public GameData()   // 생성자 (새 게임 상태)
	{
		for ( Ingredient ing : Ingredient.values() )   // 모든 재료를
			stock.put( ing, ing.start );   // 시작 재고로 채움
		for ( Upgrade u : Upgrade.values() )   // 모든 업그레이드를
			levels.put( u, 0 );   // 레벨 0 으로
	}

	// ------------------------------------------------------------------
	//  평판 : 지금까지 받은 모든 점수(만족 5, 보통 3, 불만 1)의 평균. 최대 5.0
	// ------------------------------------------------------------------
	public double reputation()   // 평판 (점수 평균, 최대 5.0)
	{
		return Math.min( 5.0, ratingSum / ratingCount );   // 합계 / 개수, 5 를 넘지 않게
	}

	public void addRating( Reaction r )   // 손님 반응을 평판에 더하는 메소드
	{
		ratingSum += r.rating;   // 점수 더하기
		ratingCount++;   // 개수 +1
		if ( r == Reaction.GOOD ) todayGood++;   // 만족이면 오늘 만족 +1
		else if ( r == Reaction.NORMAL ) todayNormal++;   // 보통이면 오늘 보통 +1
		else todayBad++;   // 아니면 오늘 불만 +1
	}

	public void resetToday()   // 오늘 기록 초기화 (하루 시작할 때)
	{
		todayEarn = 0;   // 매출 0
		todayGood = todayNormal = todayBad = 0;   // 반응 개수 0
		todayRemakes = 0;   // 다시 만들기 0
	}

	public int level( Upgrade u ) { return levels.get( u ); }   // 업그레이드 레벨 꺼내기

	// ------------------------------------------------------------------
	//  오늘 받을 손님 수 : 1~5일차 3명, 6~10일차 4명, 11일차부터 5명
	//                     + 좌석 확장 업그레이드 1레벨당 1명 (최대 10명)
	// ------------------------------------------------------------------
	public int customersToday()   // 오늘 올 손님 수
	{
		int base = day <= 5 ? 3 : ( day <= 10 ? 4 : 5 );   // 5일차까지 3명, 10일차까지 4명, 그 뒤 5명
		return Math.min( 10, base + level( Upgrade.SEAT ) );   // 좌석 레벨만큼 더함 (최대 10명)
	}

	// ------------------------------------------------------------------
	//  해금
	// ------------------------------------------------------------------
	// 해금됐는지 (부재료는 항상 true, 기본 술은 집합에 있어야 함)
	public boolean isUnlocked( Ingredient ing ) { return !ing.base || unlocked.contains( ing ); }

	public boolean buyRecipeBook()   // 레시피 북 사기
	{
		if ( recipeBook || money < RECIPE_BOOK_PRICE ) return false;   // 이미 있거나 돈이 모자라면 실패
		money -= RECIPE_BOOK_PRICE;   // 돈 빼기
		recipeBook = true;   // 보유 표시
		return true;   // 성공
	}

	// 기본 술 해금 (레시피 북이 있어야 가능). 해금하면 재고 10개를 덤으로 준다
	public boolean unlockSpirit( Ingredient ing )   // 기본 술 해금하기
	{
		// 레시피 북이 없거나, 이미 열렸거나, 돈이 모자라면 실패
		if ( !recipeBook || isUnlocked( ing ) || money < ing.unlock ) return false;
		money -= ing.unlock;   // 돈 빼기
		unlocked.add( ing );   // 해금 집합에 추가
		stock.put( ing, stockOf( ing ) + Ingredient.PACK_SIZE );   // 재고 10개 같이 줌
		StringBuilder sb = new StringBuilder();   // 새 메뉴 이름을 이어 붙일 곳
		for ( Recipe r : Recipe.values() )   // 모든 레시피를 보면서
			if ( r.baseSpirit() == ing ) {   // 이 술이 기본 술인 칵테일이면
				if ( sb.length() > 0 ) sb.append( ", " );   // 두 번째부터 쉼표
				sb.append( r.name );   // 이름 붙이기
			}
		newMenuNote = ( newMenuNote.isEmpty() ? "" : newMenuNote + ", " ) + sb;   // 다음 날 아침 안내 글에 추가
		return true;   // 성공
	}

	// ------------------------------------------------------------------
	//  돈 계산
	// ------------------------------------------------------------------
	// 가격 배율 : 메뉴 고급화 1.45배씩 × 메뉴 다양성 보너스 (해금한 술 1종마다 +10%)
	public double priceMultiplier()   // 칵테일 가격 배율
	{
		// 1.45^메뉴 고급화 레벨 × (1 + 해금한 술 개수 추가분 10%)
		return Math.pow( 1.45, level( Upgrade.PRICE ) ) * ( 1 + 0.1 * ( unlocked.size() - 1 ) );
	}

	// 손님이 내는 돈. bonus = 변칙 손님 보너스 배율 (보통 손님은 1.0)
	public long payment( Recipe r, Reaction reaction, double bonus )   // 손님이 낼 돈을 계산하는 메소드
	{
		double price = r.price * priceMultiplier();   // 기본 가격 × 배율
		double pay;   // 낼 돈
		if ( reaction == Reaction.GOOD )   // 만족이면
			// 가격 × (0.5 + 0.2 × 평판) × 팁 보너스 × 변칙 손님 보너스
			pay = price * ( 0.5 + 0.2 * reputation() ) * ( 1 + 0.1 * level( Upgrade.TIP ) ) * bonus;
		else if ( reaction == Reaction.NORMAL )   // 보통이면
			pay = price * 0.6;   // 가격의 60%
		else   // 불만이면
			pay = 0;   // 0원
		return Math.round( pay / 100.0 ) * 100;   // 100원 단위
	}

	// 지금 메뉴의 평균 가격 (공과금 계산용)
	public double averageMenuPrice()   // 지금 메뉴의 평균 가격 (다시 만들기 벌금 계산용)
	{
		ArrayList<Recipe> menu = Recipe.available( this );   // 주문 가능한 메뉴
		double sum = 0;   // 합계
		for ( Recipe r : menu ) sum += r.price;   // 가격 더하기
		// 평균 × 배율 (메뉴가 0개여도 나누기 오류가 나지 않게)
		return sum / Math.max( 1, menu.size() ) * priceMultiplier();
	}

	// 하루 끝 공과금 내기 (수도세 / 전기세 / 부가세). 돈이 마이너스가 될 수도 있다 -> 파산
	public void payBills()   // 하루 공과금 내기 (Game.endDay 가 부름)
	{
		// 총액 = 매출의 10% (최소 3000원) + 다시 만들기 횟수 × 평균 가격의 절반
		double total = Math.max( 3000, todayEarn * 0.10 ) + todayRemakes * averageMenuPrice() * 0.5;
		billWater = Math.round( total * 0.3 / 100 ) * 100;   // 수도세 30%
		billPower = Math.round( total * 0.3 / 100 ) * 100;   // 전기세 30%
		billTax   = Math.round( total * 0.4 / 100 ) * 100;   // 부가세 40%
		money -= billWater + billPower + billTax;   // 돈에서 빼기
	}

	public boolean isBankrupt() { return money < 0; }   // 돈이 마이너스면 파산

	// ------------------------------------------------------------------
	//  재고
	// ------------------------------------------------------------------
	public int stockOf( Ingredient ing ) { return stock.get( ing ); }   // 재고 개수 꺼내기

	// 재료 1개 사용. 없으면 예외를 던진다 (16장 예외)
	// 재료 하나 쓰기 (없으면 OutOfStockException 을 던짐)
	public void useStock( Ingredient ing ) throws OutOfStockException
	{
		int n = stockOf( ing );   // 지금 개수
		if ( n <= 0 )   // 0개 이하면
			throw new OutOfStockException( ing );   // 예외를 던짐 -> MakePanel 이 받아서 "재고 없음" 표시
		stock.put( ing, n - 1 );   // 하나 줄이기
	}

	public boolean buyStock( Ingredient ing )   // 재고 10개 사기
	{
		if ( !isUnlocked( ing ) || money < ing.packPrice ) return false;   // 잠겼거나 돈이 모자라면 실패
		money -= ing.packPrice;   // 돈 빼기
		stock.put( ing, stockOf( ing ) + Ingredient.PACK_SIZE );   // 10개 더하기
		return true;   // 성공
	}

	public boolean buyUpgrade( Upgrade u )   // 업그레이드 사기
	{
		int lv = level( u );   // 지금 레벨
		if ( lv >= u.maxLevel || money < u.cost( lv ) ) return false;   // 최고 레벨이거나 돈이 모자라면 실패
		money -= u.cost( lv );   // 가격만큼 돈 빼기
		levels.put( u, lv + 1 );   // 레벨 +1
		return true;   // 성공
	}

	// ------------------------------------------------------------------
	//  여주인공 : 3일차에 처음 오고, 그 뒤로는 3~4일마다 무작위로 온다
	// ------------------------------------------------------------------
	public boolean isHeroineDay()   // 오늘 서하가 오는 날인지
	{
		// 정해진 날이고, 70일차 이내이고, 아직 안 떠났고
		return day == nextHeroineDay && day <= HEROINE_LAST_DAY && !heroineGone
		       // 방문이 10번 미만이고 호감도가 아직 100 미만이면
		       && heroineVisit < HeroineStory.VISIT_COUNT && affection < MAX_AFFECTION;
	}

	// 오늘 왔으니 다음 방문 날짜 정하기 (3일 뒤 또는 4일 뒤)
	public void scheduleNextHeroine( Random rand )   // 다음 방문 날짜 정하기
	{
		nextHeroineDay = day + 3 + rand.nextInt( 2 );   // 3 ~ 4일 뒤
	}

	public void addAffection( int delta )   // 호감도 더하기/빼기
	{
		affection = Math.max( 0, Math.min( MAX_AFFECTION, affection + delta ) );   // 0 ~ 100 사이로 고정
	}

	// ==================================================================
	//  저장 / 불러오기 (17장 파일 입출력) -> 실제 파일 읽기/쓰기는 SaveFile (수업 원본 GameRankingFile)
	//  파일 내용은 "이름<탭>값" 이 한 줄씩 적힌 글자 파일이라 메모장으로 열어 볼 수 있다.
	//  값이 비어 있으면 "-" 로 적는다 (빈 칸은 한 줄 읽기에서 칸 수가 모자라기 때문)
	// ==================================================================
	public void save()   // 지금 상태를 저장 파일로 쓰는 메소드 (17장 파일 출력)
	{
		ArrayList<String[]> records = new ArrayList<>();   // [키, 값] 목록
		put( records, "playerName", playerName );   // 주인공 이름
		put( records, "shopName", shopName );   // 가게 이름
		put( records, "day", day );   // 날짜
		put( records, "money", money );   // 돈
		put( records, "ratingSum", ratingSum );   // 평판 합계
		put( records, "ratingCount", ratingCount );   // 평판 개수
		put( records, "recipeBook", recipeBook );   // 레시피 북
		for ( Ingredient ing : unlocked )   // 해금한 술마다
			put( records, "unlocked." + ing.name(), true );   // "unlocked.GIN" 같은 키로 저장
		put( records, "affection", affection );   // 호감도
		put( records, "heroineVisit", heroineVisit );   // 방문 횟수
		put( records, "nextHeroineDay", nextHeroineDay );   // 다음 방문 날
		put( records, "heroineGone", heroineGone );   // 떠났는지
		put( records, "heroineFirst", heroineFirst == null ? "" : heroineFirst.name() );   // 처음 준 칵테일 (없으면 빈 글)
		put( records, "heroineLast", heroineLast == null ? "" : heroineLast.name() );   // 마지막 준 칵테일
		put( records, "newMenuNote", newMenuNote );   // 새 메뉴 안내
		for ( Ingredient ing : Ingredient.values() )   // 모든 재료마다
			put( records, "stock." + ing.name(), stockOf( ing ) );   // "stock.TONIC" 같은 키로 재고 저장
		for ( Upgrade u : Upgrade.values() )   // 업그레이드마다
			put( records, "level." + u.name(), level( u ) );   // "level.SEAT" 같은 키로 레벨 저장
		try {   // 예외가 날 수 있는 부분
			SaveFile.save( SAVE_FILE.getPath(), records );   // SaveFile 로 파일에 씀
		} catch ( IOException e ) {   // 쓰기에 실패하면
			System.out.println( "저장 실패 : " + e.getMessage() );   // 콘솔에 알리고 게임은 계속
		}
	}

	private static void put( ArrayList<String[]> records, String key, Object value )   // 목록에 [키, 값] 한 줄을 넣는 도우미
	{
		String v = String.valueOf( value );   // 어떤 값이든 글자로 바꿈
		records.add( new String[] { key, v.isEmpty() ? "-" : v } );   // 빈 글이면 "-" 로 저장 (탭 구분이 깨지지 않게)
	}

	// 저장 파일을 읽어서 GameData 를 만든다. 파일이 없으면 null
	public static GameData load()   // 저장 파일을 읽어 GameData 를 만드는 메소드 (17장 파일 입력)
	{
		ArrayList<String[]> records;   // 읽은 줄 목록
		try {   // 예외가 날 수 있는 부분
			records = SaveFile.load( SAVE_FILE.getPath() );   // SaveFile 로 파일 읽기
		} catch ( IOException e ) {   // 파일이 없거나 못 읽으면
			System.out.println( "불러오기 실패 : " + e.getMessage() );   // 콘솔에 알리고
			return null;   // null (이어하기 불가)
		}
		if ( records.isEmpty() ) return null;   // 빈 파일이면 null

		GameData d = new GameData();   // 새 데이터를 만들고 읽은 값으로 덮어씀
		for ( String[] r : records ) {   // 한 줄씩
			String key = r[ 0 ], value = r[ 1 ].equals( "-" ) ? "" : r[ 1 ];   // 키와 값 ("-" 는 빈 글로 되돌림)
			try {   // 줄 하나가 망가져도 나머지는 읽도록
				switch ( key ) {   // 키에 따라 나눔
					case "playerName":     d.playerName = value; break;   // 주인공 이름
					case "shopName":       d.shopName = value; break;   // 가게 이름
					case "day":            d.day = Integer.parseInt( value ); break;   // 날짜 (글 -> 정수)
					case "money":          d.money = Long.parseLong( value ); break;   // 돈 (글 -> long)
					case "ratingSum":      d.ratingSum = Double.parseDouble( value ); break;   // 평판 합계 (글 -> 실수)
					case "ratingCount":    d.ratingCount = Integer.parseInt( value ); break;   // 평판 개수
					// 레시피 북 (글 -> true/false)
					case "recipeBook":     d.recipeBook = Boolean.parseBoolean( value ); break;
					case "affection":      d.affection = Integer.parseInt( value ); break;   // 호감도
					case "heroineVisit":   d.heroineVisit = Integer.parseInt( value ); break;   // 방문 횟수
					case "nextHeroineDay": d.nextHeroineDay = Integer.parseInt( value ); break;   // 다음 방문 날
					case "heroineGone":    d.heroineGone = Boolean.parseBoolean( value ); break;   // 떠났는지
					// 처음 준 칵테일 (이름 -> 열거형)
					case "heroineFirst":   d.heroineFirst = value.isEmpty() ? null : Recipe.valueOf( value ); break;
					// 마지막 준 칵테일
					case "heroineLast":    d.heroineLast = value.isEmpty() ? null : Recipe.valueOf( value ); break;
					case "newMenuNote":    d.newMenuNote = value; break;   // 새 메뉴 안내
					default:   // 위에 없는 키는
						if ( key.startsWith( "unlocked." ) )   // "unlocked." 으로 시작하면
							// 뒤 글자로 재료를 찾아 해금 집합에 추가
							d.unlocked.add( Ingredient.valueOf( key.substring( 9 ) ) );
						else if ( key.startsWith( "stock." ) )   // "stock." 으로 시작하면
							// 재고 개수 저장
							d.stock.put( Ingredient.valueOf( key.substring( 6 ) ), Integer.parseInt( value ) );
						else if ( key.startsWith( "level." ) )   // "level." 으로 시작하면
							// 업그레이드 레벨 저장
							d.levels.put( Upgrade.valueOf( key.substring( 6 ) ), Integer.parseInt( value ) );
				}
			} catch ( IllegalArgumentException e ) {   // 숫자나 이름이 잘못된 줄이면
				// 숫자가 아닌 값(NumberFormatException)이나 모르는 이름은 건너뛴다 (16장 예외 처리)
				System.out.println( "저장 파일의 알 수 없는 줄 건너뜀 : " + key );   // 그 줄만 건너뜀
			}
		}
		return d;   // 완성된 데이터를 돌려줌
	}

	// ------------------------------------------------------------------
	//  재고가 없을 때 던지는 예외 (16장 예외 처리 - 사용자 정의 예외)
	//  useStock() 에서 throw 하고, 제조 화면(MakePanel)에서 try-catch 로 받아 안내를 띄운다
	// ------------------------------------------------------------------
	public static class OutOfStockException extends Exception   // 재고가 없을 때 던지는 예외 (16장 사용자 정의 예외)
	{
		public OutOfStockException( Ingredient ing )   // 생성자 : 어떤 재료인지 받음
		{
			super( ing.name + " 재고가 없어요!" );   // 부모(Exception)에 오류 메시지를 넘김
		}
	}

	public static boolean hasSave()  { return SAVE_FILE.exists(); }   // 저장 파일이 있는지
	public static void deleteSave()  { SAVE_FILE.delete(); }   // 저장 파일 지우기

	// 저장된 날짜만 살짝 읽기 (시작 화면의 "이어하기 (N일차)" 표시용)
	public static int savedDay()   // 저장된 날짜 (시작 화면 "이어하기 (N일차부터)" 에 표시)
	{
		GameData d = load();   // 저장 파일 읽기
		return d == null ? 1 : d.day;   // 없으면 1, 있으면 그 날짜
	}
}
