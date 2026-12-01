package cocktailbar;

import java.io.*;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Random;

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
public class GameData
{
	public static final long GOAL = 1_000_000_000L;   // 엔딩 A 조건 : 10억
	public static final int HEROINE_LAST_DAY = 70;    // 엔딩 B 조건 : 70일차 안에 호감도 100
	public static final int MAX_AFFECTION = 100;
	public static final int MAKE_TIME = 30;           // 술 만드는 제한 시간 (초)
	public static final long RECIPE_BOOK_PRICE = 100_000;
	private static final File SAVE_FILE = new File( "cocktailbar_save.txt" );

	// ---------- 저장되는 값 ----------
	public String playerName = "나";        // 주인공 이름 (프롤로그 뒤에 입력)
	public String shopName = "BAR";         // 가게 이름 (바 간판에 새겨진다)
	public int day = 1;                     // 오늘이 몇 일차인가
	public long money = 50000;              // 가진 돈 (시작 5만 원)
	private double ratingSum = 3.0;         // 평판 계산용 : 점수 합계 (처음엔 3점짜리 하나로 시작)
	private int ratingCount = 1;            //              점수 개수
	public boolean recipeBook = false;      // 레시피 북을 샀는가 (사야 다른 술을 해금할 수 있다)
	public final EnumSet<Ingredient> unlocked = EnumSet.of( Ingredient.RUM );   // 해금한 기본 술 (처음엔 럼만)
	public final EnumMap<Ingredient, Integer> stock = new EnumMap<>( Ingredient.class );
	public final EnumMap<Upgrade, Integer> levels = new EnumMap<>( Upgrade.class );
	public int affection = 0;               // 여주인공 호감도 (0~100)
	public int heroineVisit = 0;            // 여주인공이 몇 번 왔는가 (0~10)
	public int nextHeroineDay = 3;          // 여주인공이 다음에 오는 날 (처음은 3일차 고정)
	public boolean heroineGone = false;     // 마지막 방문이 끝나서 더 이상 오지 않음
	public Recipe heroineFirst = null;      // 여주인공에게 처음 준 칵테일 (이야기에서 다시 찾음)
	public Recipe heroineLast = null;       // 여주인공에게 마지막으로 준 칵테일

	// ---------- 오늘 하루 기록 (저장하지 않음) ----------
	public long todayEarn;
	public int todayGood, todayNormal, todayBad;
	public int todayRemakes;                // 오늘 "다시 만들기 / 비우기" 한 횟수 -> 공과금이 오른다
	public long billWater, billPower, billTax;   // 마지막 결산 때 낸 공과금
	public String newMenuNote = "";         // 다음 날 아침에 보여 줄 "새 메뉴" 안내

	public GameData()
	{
		for ( Ingredient ing : Ingredient.values() )
			stock.put( ing, ing.start );
		for ( Upgrade u : Upgrade.values() )
			levels.put( u, 0 );
	}

	// ------------------------------------------------------------------
	//  평판 : 지금까지 받은 모든 점수(만족 5, 보통 3, 불만 1)의 평균. 최대 5.0
	// ------------------------------------------------------------------
	public double reputation()
	{
		return Math.min( 5.0, ratingSum / ratingCount );
	}

	public void addRating( Reaction r )
	{
		ratingSum += r.rating;
		ratingCount++;
		if ( r == Reaction.GOOD ) todayGood++;
		else if ( r == Reaction.NORMAL ) todayNormal++;
		else todayBad++;
	}

	public void resetToday()
	{
		todayEarn = 0;
		todayGood = todayNormal = todayBad = 0;
		todayRemakes = 0;
	}

	public int level( Upgrade u ) { return levels.get( u ); }

	// ------------------------------------------------------------------
	//  오늘 받을 손님 수 : 1~5일차 3명, 6~10일차 4명, 11일차부터 5명
	//                     + 좌석 확장 업그레이드 1레벨당 1명 (최대 10명)
	// ------------------------------------------------------------------
	public int customersToday()
	{
		int base = day <= 5 ? 3 : ( day <= 10 ? 4 : 5 );
		return Math.min( 10, base + level( Upgrade.SEAT ) );
	}

	// ------------------------------------------------------------------
	//  해금
	// ------------------------------------------------------------------
	public boolean isUnlocked( Ingredient ing ) { return !ing.base || unlocked.contains( ing ); }

	public boolean buyRecipeBook()
	{
		if ( recipeBook || money < RECIPE_BOOK_PRICE ) return false;
		money -= RECIPE_BOOK_PRICE;
		recipeBook = true;
		return true;
	}

	// 기본 술 해금 (레시피 북이 있어야 가능). 해금하면 재고 10개를 덤으로 준다
	public boolean unlockSpirit( Ingredient ing )
	{
		if ( !recipeBook || isUnlocked( ing ) || money < ing.unlock ) return false;
		money -= ing.unlock;
		unlocked.add( ing );
		stock.put( ing, stockOf( ing ) + Ingredient.PACK_SIZE );
		StringBuilder sb = new StringBuilder();
		for ( Recipe r : Recipe.values() )
			if ( r.baseSpirit() == ing ) {
				if ( sb.length() > 0 ) sb.append( ", " );
				sb.append( r.name );
			}
		newMenuNote = ( newMenuNote.isEmpty() ? "" : newMenuNote + ", " ) + sb;
		return true;
	}

	// ------------------------------------------------------------------
	//  돈 계산
	// ------------------------------------------------------------------
	// 가격 배율 : 메뉴 고급화 1.45배씩 × 메뉴 다양성 보너스 (해금한 술 1종마다 +10%)
	public double priceMultiplier()
	{
		return Math.pow( 1.45, level( Upgrade.PRICE ) ) * ( 1 + 0.1 * ( unlocked.size() - 1 ) );
	}

	// 손님이 내는 돈. bonus = 변칙 손님 보너스 배율 (보통 손님은 1.0)
	public long payment( Recipe r, Reaction reaction, double bonus )
	{
		double price = r.price * priceMultiplier();
		double pay;
		if ( reaction == Reaction.GOOD )
			pay = price * ( 0.5 + 0.2 * reputation() ) * ( 1 + 0.1 * level( Upgrade.TIP ) ) * bonus;
		else if ( reaction == Reaction.NORMAL )
			pay = price * 0.6;
		else
			pay = 0;
		return Math.round( pay / 100.0 ) * 100;   // 100원 단위
	}

	// 지금 메뉴의 평균 가격 (공과금 계산용)
	public double averageMenuPrice()
	{
		ArrayList<Recipe> menu = Recipe.available( this );
		double sum = 0;
		for ( Recipe r : menu ) sum += r.price;
		return sum / Math.max( 1, menu.size() ) * priceMultiplier();
	}

	// 하루 끝 공과금 내기 (수도세 / 전기세 / 부가세). 돈이 마이너스가 될 수도 있다 -> 파산
	public void payBills()
	{
		double total = Math.max( 3000, todayEarn * 0.10 ) + todayRemakes * averageMenuPrice() * 0.5;
		billWater = Math.round( total * 0.3 / 100 ) * 100;
		billPower = Math.round( total * 0.3 / 100 ) * 100;
		billTax   = Math.round( total * 0.4 / 100 ) * 100;
		money -= billWater + billPower + billTax;
	}

	public boolean isBankrupt() { return money < 0; }

	// ------------------------------------------------------------------
	//  재고
	// ------------------------------------------------------------------
	public int stockOf( Ingredient ing ) { return stock.get( ing ); }

	// 재료 1개 사용. 없으면 예외를 던진다 (16장 예외)
	public void useStock( Ingredient ing ) throws OutOfStockException
	{
		int n = stockOf( ing );
		if ( n <= 0 )
			throw new OutOfStockException( ing );
		stock.put( ing, n - 1 );
	}

	public boolean buyStock( Ingredient ing )
	{
		if ( !isUnlocked( ing ) || money < ing.packPrice ) return false;
		money -= ing.packPrice;
		stock.put( ing, stockOf( ing ) + Ingredient.PACK_SIZE );
		return true;
	}

	public boolean buyUpgrade( Upgrade u )
	{
		int lv = level( u );
		if ( lv >= u.maxLevel || money < u.cost( lv ) ) return false;
		money -= u.cost( lv );
		levels.put( u, lv + 1 );
		return true;
	}

	// ------------------------------------------------------------------
	//  여주인공 : 3일차에 처음 오고, 그 뒤로는 3~4일마다 무작위로 온다
	// ------------------------------------------------------------------
	public boolean isHeroineDay()
	{
		return day == nextHeroineDay && day <= HEROINE_LAST_DAY && !heroineGone
		       && heroineVisit < HeroineStory.VISIT_COUNT && affection < MAX_AFFECTION;
	}

	// 오늘 왔으니 다음 방문 날짜 정하기 (3일 뒤 또는 4일 뒤)
	public void scheduleNextHeroine( Random rand )
	{
		nextHeroineDay = day + 3 + rand.nextInt( 2 );
	}

	public void addAffection( int delta )
	{
		affection = Math.max( 0, Math.min( MAX_AFFECTION, affection + delta ) );
	}

	// ==================================================================
	//  저장 / 불러오기 (17장 파일 입출력) -> 실제 파일 읽기/쓰기는 SaveFile (수업 원본 GameRankingFile)
	//  파일 내용은 "이름<탭>값" 이 한 줄씩 적힌 글자 파일이라 메모장으로 열어 볼 수 있다.
	//  값이 비어 있으면 "-" 로 적는다 (빈 칸은 한 줄 읽기에서 칸 수가 모자라기 때문)
	// ==================================================================
	public void save()
	{
		ArrayList<String[]> records = new ArrayList<>();
		put( records, "playerName", playerName );
		put( records, "shopName", shopName );
		put( records, "day", day );
		put( records, "money", money );
		put( records, "ratingSum", ratingSum );
		put( records, "ratingCount", ratingCount );
		put( records, "recipeBook", recipeBook );
		for ( Ingredient ing : unlocked )
			put( records, "unlocked." + ing.name(), true );
		put( records, "affection", affection );
		put( records, "heroineVisit", heroineVisit );
		put( records, "nextHeroineDay", nextHeroineDay );
		put( records, "heroineGone", heroineGone );
		put( records, "heroineFirst", heroineFirst == null ? "" : heroineFirst.name() );
		put( records, "heroineLast", heroineLast == null ? "" : heroineLast.name() );
		put( records, "newMenuNote", newMenuNote );
		for ( Ingredient ing : Ingredient.values() )
			put( records, "stock." + ing.name(), stockOf( ing ) );
		for ( Upgrade u : Upgrade.values() )
			put( records, "level." + u.name(), level( u ) );
		try {
			SaveFile.save( SAVE_FILE.getPath(), records );
		} catch ( IOException e ) {
			System.out.println( "저장 실패 : " + e.getMessage() );
		}
	}

	private static void put( ArrayList<String[]> records, String key, Object value )
	{
		String v = String.valueOf( value );
		records.add( new String[] { key, v.isEmpty() ? "-" : v } );
	}

	// 저장 파일을 읽어서 GameData 를 만든다. 파일이 없으면 null
	public static GameData load()
	{
		ArrayList<String[]> records;
		try {
			records = SaveFile.load( SAVE_FILE.getPath() );
		} catch ( IOException e ) {
			System.out.println( "불러오기 실패 : " + e.getMessage() );
			return null;
		}
		if ( records.isEmpty() ) return null;

		GameData d = new GameData();
		for ( String[] r : records ) {
			String key = r[ 0 ], value = r[ 1 ].equals( "-" ) ? "" : r[ 1 ];
			try {
				switch ( key ) {
					case "playerName":     d.playerName = value; break;
					case "shopName":       d.shopName = value; break;
					case "day":            d.day = Integer.parseInt( value ); break;
					case "money":          d.money = Long.parseLong( value ); break;
					case "ratingSum":      d.ratingSum = Double.parseDouble( value ); break;
					case "ratingCount":    d.ratingCount = Integer.parseInt( value ); break;
					case "recipeBook":     d.recipeBook = Boolean.parseBoolean( value ); break;
					case "affection":      d.affection = Integer.parseInt( value ); break;
					case "heroineVisit":   d.heroineVisit = Integer.parseInt( value ); break;
					case "nextHeroineDay": d.nextHeroineDay = Integer.parseInt( value ); break;
					case "heroineGone":    d.heroineGone = Boolean.parseBoolean( value ); break;
					case "heroineFirst":   d.heroineFirst = value.isEmpty() ? null : Recipe.valueOf( value ); break;
					case "heroineLast":    d.heroineLast = value.isEmpty() ? null : Recipe.valueOf( value ); break;
					case "newMenuNote":    d.newMenuNote = value; break;
					default:
						if ( key.startsWith( "unlocked." ) )
							d.unlocked.add( Ingredient.valueOf( key.substring( 9 ) ) );
						else if ( key.startsWith( "stock." ) )
							d.stock.put( Ingredient.valueOf( key.substring( 6 ) ), Integer.parseInt( value ) );
						else if ( key.startsWith( "level." ) )
							d.levels.put( Upgrade.valueOf( key.substring( 6 ) ), Integer.parseInt( value ) );
				}
			} catch ( IllegalArgumentException e ) {
				// 숫자가 아닌 값(NumberFormatException)이나 모르는 이름은 건너뛴다 (16장 예외 처리)
				System.out.println( "저장 파일의 알 수 없는 줄 건너뜀 : " + key );
			}
		}
		return d;
	}

	// ------------------------------------------------------------------
	//  재고가 없을 때 던지는 예외 (16장 예외 처리 - 사용자 정의 예외)
	//  useStock() 에서 throw 하고, 제조 화면(MakePanel)에서 try-catch 로 받아 안내를 띄운다
	// ------------------------------------------------------------------
	public static class OutOfStockException extends Exception
	{
		public OutOfStockException( Ingredient ing )
		{
			super( ing.name + " 재고가 없어요!" );
		}
	}

	public static boolean hasSave()  { return SAVE_FILE.exists(); }
	public static void deleteSave()  { SAVE_FILE.delete(); }

	// 저장된 날짜만 살짝 읽기 (시작 화면의 "이어하기 (N일차)" 표시용)
	public static int savedDay()
	{
		GameData d = load();
		return d == null ? 1 : d.day;
	}
}
