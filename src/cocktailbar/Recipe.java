package cocktailbar;   // 이 파일이 cocktailbar 패키지에 속한다는 선언

import java.util.ArrayList;   // 목록(ArrayList)
import java.util.EnumMap;   // 열거형을 키로 쓰는 맵(EnumMap)
import java.util.Map;   // 맵 공통 타입(Map)

// ===================================================================
//  칵테일 레시피 21종 (18장 열거형 + 제네릭 EnumMap)
// ===================================================================
//  사용자가 준 술 그림 21종(texture/drink 폴더)마다 조합식을 정했다.
//
//  읽는 법 :  GIN_TONIC( "진 토닉", 12000, Glass.HIGHBALL, "탄산,깔끔,쌉쌀", "GinTonic",
//                         Ingredient.GIN, 1, Ingredient.TONIC, 2 )
//   -> 이름 "진 토닉", 기본 가격 12,000원, (세 번째 숫자는 예전 일차 해금용, 지금은 안 씀), 하이볼 잔에 담아야 정답,
//      분위기 태그(손님이 기분으로 주문할 때 쓰임), 그림 폴더 이름,
//      재료 : 진 1번 + 토닉워터 2번 클릭
//
//  ※ 재료 "개수"까지 정확히 맞아야 정답이다. 하나만 틀리면 '보통', 그 이상 틀리면 '불만'.
//  ※ 그 칵테일의 "기본 술"이 해금되어야 손님이 주문한다. (처음엔 럼 칵테일 4종만)
//  ※ 처음엔 [레시피 메모]로 럼 칵테일만 볼 수 있고, 레시피 북(100,000원)을 사면 전부 보인다.
public enum Recipe   // 칵테일 레시피 열거형 (21종)
{
	// ---------- 진 / 럼 / 위스키 / 데킬라 기본 메뉴 ----------
	// 진 온더락 : 이름, 기본 가격, 정답 잔, 분위기 태그, 그림 폴더
	GIN_ROCK       ( "진 온더락",     10000, Glass.ROCKS,     "독함,깔끔",      "Gin",
	                 Ingredient.GIN, 2 ),   // 재료와 개수 (재료, 개수, 재료, 개수 …)
	GIN_TONIC      ( "진 토닉",       12000, Glass.HIGHBALL,  "탄산,깔끔,쌉쌀", "GinTonic",   // 진 토닉
	                 Ingredient.GIN, 1, Ingredient.TONIC, 2 ),   // 진 토닉 재료와 개수
	CUBA_LIBRE     ( "쿠바 리브레",   13000, Glass.HIGHBALL,  "탄산,달콤",      "CubaLibre",   // 쿠바 리브레
	                 Ingredient.RUM, 1, Ingredient.COLA, 2, Ingredient.LIME, 1 ),   // 쿠바 리브레 재료와 개수
	JACK_AND_COKE  ( "잭 앤 코크",    12000, Glass.ROCKS,     "탄산,달콤",      "JackAndCoke",   // 잭 앤 코크
	                 Ingredient.WHISKY, 1, Ingredient.COLA, 2 ),   // 잭 앤 코크 재료와 개수
	RANCH_WATER    ( "랜치 워터",     13000, Glass.HIGHBALL,  "탄산,상큼,깔끔", "RanchWater",   // 랜치 워터
	                 Ingredient.TEQUILA, 1, Ingredient.LIME, 1, Ingredient.SODA, 2 ),   // 랜치 워터 재료와 개수

	// ---------- 조금 복잡한 메뉴 ----------
	MOJITO         ( "모히토",        16000, Glass.HIGHBALL,  "탄산,상큼,달콤", "Mojito",   // 모히토
	                 // 모히토 재료와 개수
	                 Ingredient.RUM, 1, Ingredient.LIME, 1, Ingredient.SYRUP, 1, Ingredient.MINT, 1, Ingredient.SODA, 1 ),
	MARGARITA      ( "마가리타",      16000, Glass.MARTINI,   "상큼,독함",      "Margarita",   // 마가리타
	                 Ingredient.TEQUILA, 2, Ingredient.LIME, 1, Ingredient.SYRUP, 1 ),   // 마가리타 재료와 개수
	DAIQUIRI       ( "다이키리",      15000, Glass.MARTINI,   "상큼,달콤",      "Daiquiri",   // 다이키리
	                 Ingredient.RUM, 2, Ingredient.LIME, 1, Ingredient.SYRUP, 1 ),   // 다이키리 재료와 개수
	TOM_COLLINS    ( "톰 콜린스",     15000, Glass.HIGHBALL,  "탄산,상큼",      "TomCollins",   // 톰 콜린스
	                 // 톰 콜린스 재료와 개수
	                 Ingredient.GIN, 1, Ingredient.LEMON, 1, Ingredient.SYRUP, 1, Ingredient.SODA, 2 ),
	GIMLET         ( "김렛",          15000, Glass.FLUTE,     "상큼,깔끔",      "Gimlet",   // 김렛
	                 Ingredient.GIN, 2, Ingredient.LIME, 1, Ingredient.SYRUP, 1 ),   // 김렛 재료와 개수

	// ---------- 과일/리큐어 메뉴 ----------
	COSMOPOLITAN   ( "코스모폴리탄",  19000, Glass.MARTINI,   "상큼,붉은",      "Cosmopolitan",   // 코스모폴리탄
	                 Ingredient.VODKA, 1, Ingredient.CRANBERRY, 1, Ingredient.LIME, 1 ),   // 코스모폴리탄 재료와 개수
	TEQUILA_SUNRISE( "데킬라 선라이즈",19000, Glass.HURRICANE, "달콤,붉은,열대", "TequilaSunrise",   // 데킬라 선라이즈
	                 Ingredient.TEQUILA, 1, Ingredient.ORANGE, 2, Ingredient.GRENADINE, 1 ),   // 데킬라 선라이즈 재료와 개수
	SEX_ON_THE_BEACH( "섹스 온 더 비치",20000, Glass.HURRICANE, "달콤,붉은,열대", "SexOnTheBeach",   // 섹스 온 더 비치
	                 Ingredient.VODKA, 1, Ingredient.ORANGE, 1, Ingredient.CRANBERRY, 1 ),   // 섹스 온 더 비치 재료와 개수
	GIN_RICKEY     ( "진 리키",       18000, Glass.FLUTE,     "탄산,상큼,깔끔", "GinRickey",   // 진 리키
	                 Ingredient.GIN, 1, Ingredient.LIME, 1, Ingredient.SODA, 2 ),   // 진 리키 재료와 개수
	GODFATHER      ( "갓파더",        21000, Glass.ROCKS,     "독함,달콤",      "Godfather",   // 갓파더
	                 Ingredient.WHISKY, 2, Ingredient.AMARETTO, 1 ),   // 갓파더 재료와 개수

	// ---------- 고급 메뉴 ----------
	PINA_COLADA    ( "피냐 콜라다",   22000, Glass.HURRICANE, "달콤,열대",      "PinaColada",   // 피냐 콜라다
	                 Ingredient.RUM, 1, Ingredient.PINEAPPLE, 2, Ingredient.COCONUT, 1 ),   // 피냐 콜라다 재료와 개수
	BLUE_LAGOON    ( "블루 라군",     22000, Glass.HURRICANE, "파랑,상큼,탄산", "BlueLagoon",   // 블루 라군
	                 // 블루 라군 재료와 개수
	                 Ingredient.VODKA, 1, Ingredient.BLUE_CURACAO, 1, Ingredient.LEMON, 1, Ingredient.SODA, 1 ),
	BLUE_MARGARITA ( "블루 마가리타", 23000, Glass.FLUTE,     "파랑,상큼",      "BlueMargarita",   // 블루 마가리타
	                 Ingredient.TEQUILA, 2, Ingredient.BLUE_CURACAO, 1, Ingredient.LIME, 1 ),   // 블루 마가리타 재료와 개수
	ESPRESSO_MARTINI( "에스프레소 마티니",25000, Glass.MARTINI, "커피,달콤",      "EspressoMartini",   // 에스프레소 마티니
	                 Ingredient.VODKA, 1, Ingredient.COFFEE, 1, Ingredient.SYRUP, 1 ),   // 에스프레소 마티니 재료와 개수
	NEW_YORK_SOUR  ( "뉴욕 사워",     26000, Glass.ROCKS,     "독함,상큼",      "NewYorkSour",   // 뉴욕 사워
	                 // 뉴욕 사워 재료와 개수
	                 Ingredient.WHISKY, 2, Ingredient.LEMON, 1, Ingredient.SYRUP, 1, Ingredient.RED_WINE, 1 ),
	PAPER_PLANE    ( "페이퍼 플레인", 24000, Glass.ROCKS,     "쌉쌀,상큼",      "PaperPlane",   // 페이퍼 플레인
	                 Ingredient.WHISKY, 1, Ingredient.APEROL, 1, Ingredient.LEMON, 1 );   // 페이퍼 플레인 재료와 개수

	public final String name;   // 칵테일 이름
	public final int price;          // 기본 가격 (업그레이드/평판에 따라 더 받는다)
	public final Glass glass;        // 정답 잔
	public final String[] tags;      // 분위기 태그
	public final String folder;      // texture/drink/<folder>/ 그림 폴더
	private final EnumMap<Ingredient, Integer> parts = new EnumMap<>( Ingredient.class );   // 재료 -> 개수 맵

	// Object... parts : (재료, 개수, 재료, 개수 ...) 를 순서대로 받는다
	// 생성자 (Object... 는 개수가 정해지지 않은 가변 인자)
	Recipe( String name, int price, Glass glass, String tags, String folder, Object... parts )
	{
		this.name = name;   // 이름 저장
		this.price = price;   // 가격 저장
		this.glass = glass;   // 정답 잔 저장
		this.tags = tags.split( "," );   // "탄산,깔끔" 을 쉼표로 잘라 배열로 저장
		this.folder = folder;   // 그림 폴더 저장
		for ( int i = 0; i < parts.length; i += 2 )   // 가변 인자를 두 칸씩 읽어서
			this.parts.put( (Ingredient) parts[ i ], (Integer) parts[ i + 1 ] );   // (재료, 개수) 로 형변환해 맵에 넣음
	}

	public Map<Ingredient, Integer> parts()  { return parts; }   // 재료 맵 꺼내기

	// 이 칵테일의 기본 술 (진/럼/보드카/데킬라/위스키 중 하나)
	public Ingredient baseSpirit()   // 이 칵테일의 기본 술을 찾는 메소드
	{
		for ( Ingredient ing : parts.keySet() )   // 재료를 하나씩 보면서
			if ( ing.base )   // 기본 술이면
				return ing;   // 그 재료를 돌려줌
		return Ingredient.RUM;   // 못 찾으면 럼 (실제로는 일어나지 않음)
	}

	// 기본 술이 해금되었으면 주문 가능
	// 기본 술이 해금됐으면 주문 가능
	public boolean isAvailable( GameData data ) { return data.isUnlocked( baseSpirit() ); }

	public boolean hasTag( String tag )   // 태그가 있는지 확인
	{
		for ( String t : tags )   // 태그를 하나씩
			if ( t.equals( tag ) )   // 같은 태그가 있으면
				return true;   // true
		return false;   // 없으면 false
	}

	// 셰이커 속 재료가 이 레시피와 "완전히" 같은가?
	public boolean matches( Mix mix )   // 셰이커 재료가 이 레시피와 똑같은지
	{
		return parts.equals( mix.parts() );   // 재료와 개수 맵이 완전히 같은지 비교
	}

	// 셰이커 속 재료와 얼마나 다른가? (재료 개수 차이의 합. 0 이면 똑같다)
	public int distance( Mix mix )   // 셰이커 재료와 개수 차이의 합 (0 이면 같음, 1 이면 1개 다름)
	{
		int diff = 0;   // 차이 합계
		for ( Ingredient ing : Ingredient.values() ) {   // 모든 재료를 보면서
			int a = parts.containsKey( ing ) ? parts.get( ing ) : 0;   // 레시피에 든 개수 (없으면 0)
			diff += Math.abs( a - mix.count( ing ) );   // 셰이커 개수와의 차이를 더함
		}
		return diff;   // 합계를 돌려줌
	}

	// 재료 설명 글 (레시피 북에 쓰임) 예) "진 1 · 토닉워터 2"
	public String partsText()   // "진 1 · 토닉워터 2" 같은 레시피 글을 만드는 메소드 (레시피 북)
	{
		StringBuilder sb = new StringBuilder();   // 글을 이어 붙일 곳
		for ( Map.Entry<Ingredient, Integer> e : parts.entrySet() ) {   // 재료와 개수를 하나씩
			if ( sb.length() > 0 ) sb.append( " · " );   // 두 번째부터는 앞에 " · "
			sb.append( e.getKey().name ).append( ' ' ).append( e.getValue() );   // "재료이름 개수" 붙이기
		}
		return sb.toString();   // 완성된 글을 돌려줌
	}

	// 이 칵테일을 잔에 담은 그림
	// [이미지] texture/drink/<폴더>/<폴더>_<잔모양>.png  (사용자가 준 그림 그대로 사용)
	//  - 위스키 잔은 얼음 그림이 2종류(얼음1개/얼음2개)인 칵테일도 있어서, 없으면 얼음1개 그림을 쓴다
	public String drinkImage( Glass g )   // 이 칵테일을 고른 잔에 담은 그림 경로
	{
		// "drink/Mojito/Mojito_highball.png" 같은 경로를 만듦
		String path = "drink/" + folder + "/" + folder + "_" + g.file + ".png";
		if ( !UI.exists( path ) && g == Glass.ROCKS )   // 그 그림이 없고 위스키 잔이면
			path = "drink/" + folder + "/" + folder + "_" + g.file + "_ice1.png";   // 얼음 버전 그림(_ice1)을 씀
		return path;   // 경로를 돌려줌
	}

	// 지금 주문 가능한 메뉴 목록 (해금된 술로 만드는 칵테일)
	public static ArrayList<Recipe> available( GameData data )   // 지금 주문 가능한 메뉴 목록
	{
		ArrayList<Recipe> list = new ArrayList<>();   // 결과 목록
		for ( Recipe r : values() )   // 21가지 레시피를 하나씩
			if ( r.isAvailable( data ) )   // 기본 술이 해금됐으면
				list.add( r );   // 추가
		return list;   // 목록을 돌려줌
	}
}
