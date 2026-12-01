package cocktailbar;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Map;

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
public enum Recipe
{
	// ---------- 진 / 럼 / 위스키 / 데킬라 기본 메뉴 ----------
	GIN_ROCK       ( "진 온더락",     10000, Glass.ROCKS,     "독함,깔끔",      "Gin",
	                 Ingredient.GIN, 2 ),
	GIN_TONIC      ( "진 토닉",       12000, Glass.HIGHBALL,  "탄산,깔끔,쌉쌀", "GinTonic",
	                 Ingredient.GIN, 1, Ingredient.TONIC, 2 ),
	CUBA_LIBRE     ( "쿠바 리브레",   13000, Glass.HIGHBALL,  "탄산,달콤",      "CubaLibre",
	                 Ingredient.RUM, 1, Ingredient.COLA, 2, Ingredient.LIME, 1 ),
	JACK_AND_COKE  ( "잭 앤 코크",    12000, Glass.ROCKS,     "탄산,달콤",      "JackAndCoke",
	                 Ingredient.WHISKY, 1, Ingredient.COLA, 2 ),
	RANCH_WATER    ( "랜치 워터",     13000, Glass.HIGHBALL,  "탄산,상큼,깔끔", "RanchWater",
	                 Ingredient.TEQUILA, 1, Ingredient.LIME, 1, Ingredient.SODA, 2 ),

	// ---------- 조금 복잡한 메뉴 ----------
	MOJITO         ( "모히토",        16000, Glass.HIGHBALL,  "탄산,상큼,달콤", "Mojito",
	                 Ingredient.RUM, 1, Ingredient.LIME, 1, Ingredient.SYRUP, 1, Ingredient.MINT, 1, Ingredient.SODA, 1 ),
	MARGARITA      ( "마가리타",      16000, Glass.MARTINI,   "상큼,독함",      "Margarita",
	                 Ingredient.TEQUILA, 2, Ingredient.LIME, 1, Ingredient.SYRUP, 1 ),
	DAIQUIRI       ( "다이키리",      15000, Glass.MARTINI,   "상큼,달콤",      "Daiquiri",
	                 Ingredient.RUM, 2, Ingredient.LIME, 1, Ingredient.SYRUP, 1 ),
	TOM_COLLINS    ( "톰 콜린스",     15000, Glass.HIGHBALL,  "탄산,상큼",      "TomCollins",
	                 Ingredient.GIN, 1, Ingredient.LEMON, 1, Ingredient.SYRUP, 1, Ingredient.SODA, 2 ),
	GIMLET         ( "김렛",          15000, Glass.FLUTE,     "상큼,깔끔",      "Gimlet",
	                 Ingredient.GIN, 2, Ingredient.LIME, 1, Ingredient.SYRUP, 1 ),

	// ---------- 과일/리큐어 메뉴 ----------
	COSMOPOLITAN   ( "코스모폴리탄",  19000, Glass.MARTINI,   "상큼,붉은",      "Cosmopolitan",
	                 Ingredient.VODKA, 1, Ingredient.CRANBERRY, 1, Ingredient.LIME, 1 ),
	TEQUILA_SUNRISE( "데킬라 선라이즈",19000, Glass.HURRICANE, "달콤,붉은,열대", "TequilaSunrise",
	                 Ingredient.TEQUILA, 1, Ingredient.ORANGE, 2, Ingredient.GRENADINE, 1 ),
	SEX_ON_THE_BEACH( "섹스 온 더 비치",20000, Glass.HURRICANE, "달콤,붉은,열대", "SexOnTheBeach",
	                 Ingredient.VODKA, 1, Ingredient.ORANGE, 1, Ingredient.CRANBERRY, 1 ),
	GIN_RICKEY     ( "진 리키",       18000, Glass.FLUTE,     "탄산,상큼,깔끔", "GinRickey",
	                 Ingredient.GIN, 1, Ingredient.LIME, 1, Ingredient.SODA, 2 ),
	GODFATHER      ( "갓파더",        21000, Glass.ROCKS,     "독함,달콤",      "Godfather",
	                 Ingredient.WHISKY, 2, Ingredient.AMARETTO, 1 ),

	// ---------- 고급 메뉴 ----------
	PINA_COLADA    ( "피냐 콜라다",   22000, Glass.HURRICANE, "달콤,열대",      "PinaColada",
	                 Ingredient.RUM, 1, Ingredient.PINEAPPLE, 2, Ingredient.COCONUT, 1 ),
	BLUE_LAGOON    ( "블루 라군",     22000, Glass.HURRICANE, "파랑,상큼,탄산", "BlueLagoon",
	                 Ingredient.VODKA, 1, Ingredient.BLUE_CURACAO, 1, Ingredient.LEMON, 1, Ingredient.SODA, 1 ),
	BLUE_MARGARITA ( "블루 마가리타", 23000, Glass.FLUTE,     "파랑,상큼",      "BlueMargarita",
	                 Ingredient.TEQUILA, 2, Ingredient.BLUE_CURACAO, 1, Ingredient.LIME, 1 ),
	ESPRESSO_MARTINI( "에스프레소 마티니",25000, Glass.MARTINI, "커피,달콤",      "EspressoMartini",
	                 Ingredient.VODKA, 1, Ingredient.COFFEE, 1, Ingredient.SYRUP, 1 ),
	NEW_YORK_SOUR  ( "뉴욕 사워",     26000, Glass.ROCKS,     "독함,상큼",      "NewYorkSour",
	                 Ingredient.WHISKY, 2, Ingredient.LEMON, 1, Ingredient.SYRUP, 1, Ingredient.RED_WINE, 1 ),
	PAPER_PLANE    ( "페이퍼 플레인", 24000, Glass.ROCKS,     "쌉쌀,상큼",      "PaperPlane",
	                 Ingredient.WHISKY, 1, Ingredient.APEROL, 1, Ingredient.LEMON, 1 );

	public final String name;
	public final int price;          // 기본 가격 (업그레이드/평판에 따라 더 받는다)
	public final Glass glass;        // 정답 잔
	public final String[] tags;      // 분위기 태그
	public final String folder;      // texture/drink/<folder>/ 그림 폴더
	private final EnumMap<Ingredient, Integer> parts = new EnumMap<>( Ingredient.class );

	// Object... parts : (재료, 개수, 재료, 개수 ...) 를 순서대로 받는다
	Recipe( String name, int price, Glass glass, String tags, String folder, Object... parts )
	{
		this.name = name;
		this.price = price;
		this.glass = glass;
		this.tags = tags.split( "," );
		this.folder = folder;
		for ( int i = 0; i < parts.length; i += 2 )
			this.parts.put( (Ingredient) parts[ i ], (Integer) parts[ i + 1 ] );
	}

	public Map<Ingredient, Integer> parts()  { return parts; }

	// 이 칵테일의 기본 술 (진/럼/보드카/데킬라/위스키 중 하나)
	public Ingredient baseSpirit()
	{
		for ( Ingredient ing : parts.keySet() )
			if ( ing.base )
				return ing;
		return Ingredient.RUM;
	}

	// 기본 술이 해금되었으면 주문 가능
	public boolean isAvailable( GameData data ) { return data.isUnlocked( baseSpirit() ); }

	public boolean hasTag( String tag )
	{
		for ( String t : tags )
			if ( t.equals( tag ) )
				return true;
		return false;
	}

	// 셰이커 속 재료가 이 레시피와 "완전히" 같은가?
	public boolean matches( Mix mix )
	{
		return parts.equals( mix.parts() );
	}

	// 셰이커 속 재료와 얼마나 다른가? (재료 개수 차이의 합. 0 이면 똑같다)
	public int distance( Mix mix )
	{
		int diff = 0;
		for ( Ingredient ing : Ingredient.values() ) {
			int a = parts.containsKey( ing ) ? parts.get( ing ) : 0;
			diff += Math.abs( a - mix.count( ing ) );
		}
		return diff;
	}

	// 재료 설명 글 (레시피 북에 쓰임) 예) "진 1 · 토닉워터 2"
	public String partsText()
	{
		StringBuilder sb = new StringBuilder();
		for ( Map.Entry<Ingredient, Integer> e : parts.entrySet() ) {
			if ( sb.length() > 0 ) sb.append( " · " );
			sb.append( e.getKey().name ).append( ' ' ).append( e.getValue() );
		}
		return sb.toString();
	}

	// 이 칵테일을 잔에 담은 그림
	// [이미지] texture/drink/<폴더>/<폴더>_<잔모양>.png  (사용자가 준 그림 그대로 사용)
	//  - 위스키 잔은 얼음 그림이 2종류(얼음1개/얼음2개)인 칵테일도 있어서, 없으면 얼음1개 그림을 쓴다
	public String drinkImage( Glass g )
	{
		String path = "drink/" + folder + "/" + folder + "_" + g.file + ".png";
		if ( !UI.exists( path ) && g == Glass.ROCKS )
			path = "drink/" + folder + "/" + folder + "_" + g.file + "_ice1.png";
		return path;
	}

	// 지금 주문 가능한 메뉴 목록 (해금된 술로 만드는 칵테일)
	public static ArrayList<Recipe> available( GameData data )
	{
		ArrayList<Recipe> list = new ArrayList<>();
		for ( Recipe r : values() )
			if ( r.isAvailable( data ) )
				list.add( r );
		return list;
	}
}
