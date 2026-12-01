package cocktailbar;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Random;

// ===================================================================
//  손님의 주문
// ===================================================================
//  주문 방식
//   1) 이름 주문 (보통 손님)     : "쿠바 리브레 한 잔 주세요."
//   2) 재료 주문 (보통 손님, 4일차부터 35%) : "럼, 콜라, 라임즙 들어간 걸로 주세요."
//   3) 기분 주문 (변칙 손님 = 수상한 손님) : "오늘 너무 더워요… 톡 쏘는 거!"
//      -> 레시피마다 붙은 "분위기 태그"(Recipe.java 의 탄산/상큼/달콤…)로 판정한다.
//         그 태그를 가진 칵테일이면 어떤 것이든 정답.
//      -> 제한 시간이 10~30초 사이 무작위. 짧을수록 돈을 더 준다 (보너스 ×1.3 ~ ×2.0)
//
//  accepts : 정답으로 인정되는 칵테일 목록 (ArrayList<Recipe>, 18장 제네릭)
public class Order
{
	public final String text;                  // 손님이 하는 말
	public final ArrayList<Recipe> accepts;    // 정답 목록
	public final double timeLimit;             // 술 만드는 제한 시간(초). 0 이하면 시간 제한 없음
	public final double bonus;                 // 만족했을 때 돈 배율 (변칙 손님만 1보다 큼)

	public Order( String text, ArrayList<Recipe> accepts, double timeLimit, double bonus )
	{
		this.text = text;
		this.accepts = accepts;
		this.timeLimit = timeLimit;
		this.bonus = bonus;
	}

	public Order( String text, ArrayList<Recipe> accepts, double timeLimit )
	{
		this( text, accepts, timeLimit, 1.0 );
	}

	// ------------------------------------------------------------------
	//  채점 : 만든 술 + 고른 잔 -> 만족 / 보통 / 불만
	//   만족 : 정답 칵테일 + 정답 잔
	//   보통 : 정답 칵테일인데 잔이 틀림  또는  재료가 딱 1개만 틀리고 잔은 맞음
	//   불만 : 그 밖의 모든 경우
	// ------------------------------------------------------------------
	public Reaction judge( Mix mix, Glass glass )
	{
		Recipe made = mix.findRecipe();
		if ( made != null && accepts.contains( made ) )
			return glass == made.glass ? Reaction.GOOD : Reaction.NORMAL;
		for ( Recipe r : accepts )
			if ( r.distance( mix ) <= 1 && glass == r.glass )
				return Reaction.NORMAL;
		return Reaction.BAD;
	}

	// 돈 계산에 쓸 칵테일 (만든 것이 정답이면 그것, 아니면 주문한 것)
	public Recipe priceRecipe( Mix mix )
	{
		Recipe made = mix.findRecipe();
		if ( made != null && accepts.contains( made ) ) return made;
		return accepts.get( 0 );
	}

	// ==================================================================
	//  주문 만들기
	// ==================================================================
	private static final String[] NAME_TEMPLATES = {
		"%s 한 잔 주세요.", "%s, 되나요?", "음… 오늘은 %s 마실래요.", "%s 부탁해요!", "여기 %s 하나요."
	};
	private static final String[] PARTS_TEMPLATES = {
		"%s 들어간 걸로 한 잔 주세요.", "%s 섞어서 만들어 줄래요?", "음… %s 넣은 거요. 이름이 기억이 안 나네."
	};

	// 기분(태그)별 대사. 태그가 같은 칵테일이면 모두 정답
	private static final HashMap<String, String[]> MOOD_LINES = new HashMap<>();
	static {
		MOOD_LINES.put( "탄산", new String[] { "오늘 너무 덥네요… 톡 쏘는 시원한 거 하나요.", "목이 칼칼해요. 탄산 들어간 걸로!" } );
		MOOD_LINES.put( "상큼", new String[] { "새콤한 걸로 기분 전환하고 싶어요.", "입안이 개운해지는 상큼한 거 주세요." } );
		MOOD_LINES.put( "달콤", new String[] { "오늘 하루 너무 썼어요… 달달한 걸로 부탁해요.", "단 게 당기네요. 달콤한 거 있나요?" } );
		MOOD_LINES.put( "독함", new String[] { "일이 하나도 안 풀렸어… 독한 걸로 줘요.", "오늘은 세게 마시고 싶네요." } );
		MOOD_LINES.put( "깔끔", new String[] { "군더더기 없이 깔끔한 한 잔이요.", "복잡한 거 말고, 깔끔한 걸로요." } );
		MOOD_LINES.put( "쌉쌀", new String[] { "달지 않고 쌉쌀한 거 좋아해요.", "어른의 맛… 쌉싸름한 걸로요." } );
		MOOD_LINES.put( "붉은", new String[] { "노을처럼 붉은 색 칵테일 있나요?", "오늘은 빨간 걸로 마시고 싶어요." } );
		MOOD_LINES.put( "열대", new String[] { "휴가 가고 싶다… 바닷가 느낌 나는 거!", "열대 과일 느낌 나는 걸로요." } );
		MOOD_LINES.put( "파랑", new String[] { "바다처럼 파란 걸로 주세요.", "파란색 칵테일, 그거 예쁘던데." } );
		MOOD_LINES.put( "커피", new String[] { "졸려 죽겠어요… 정신 번쩍 드는 거 없나요?", "커피 들어간 칵테일도 있어요?" } );
	}

	// 보통 손님의 주문 (이름 또는 재료). 제한 시간 30초
	public static Order random( GameData data, Random rand )
	{
		ArrayList<Recipe> menu = Recipe.available( data );
		Recipe pick = menu.get( rand.nextInt( menu.size() ) );
		ArrayList<Recipe> accepts = new ArrayList<>();
		String text;

		if ( data.day < 4 || rand.nextInt( 100 ) < 65 ) {
			// 이름 주문
			text = String.format( NAME_TEMPLATES[ rand.nextInt( NAME_TEMPLATES.length ) ], pick.name );
			accepts.add( pick );
		} else {
			// 재료 주문 : 재료 이름만 말한다 (개수는 레시피를 보고 맞춰야 함)
			StringBuilder sb = new StringBuilder();
			for ( Ingredient ing : pick.parts().keySet() ) {
				if ( sb.length() > 0 ) sb.append( ", " );
				sb.append( ing.name );
			}
			text = String.format( PARTS_TEMPLATES[ rand.nextInt( PARTS_TEMPLATES.length ) ], sb );
			for ( Recipe r : menu )                      // 같은 재료 조합을 쓰는 메뉴는 모두 정답
				if ( r.parts().keySet().equals( pick.parts().keySet() ) )
					accepts.add( r );
		}
		return new Order( text, accepts, GameData.MAKE_TIME );
	}

	// 변칙 손님(수상한 손님)의 주문 : 기분 주문 + 10~30초 무작위 + 보너스
	public static Order mystery( GameData data, Random rand )
	{
		ArrayList<Recipe> menu = Recipe.available( data );
		ArrayList<String> tags = new ArrayList<>( MOOD_LINES.keySet() );
		int seconds = 10 + rand.nextInt( 21 );                 // 10 ~ 30초
		double bonus = 1.3 + ( 30 - seconds ) * 0.035;          // 30초 -> ×1.3,  10초 -> ×2.0
		for ( int tries = 0; tries < 30; tries++ ) {
			String tag = tags.get( rand.nextInt( tags.size() ) );
			ArrayList<Recipe> accepts = byTag( menu, tag );
			if ( !accepts.isEmpty() ) {
				String[] lines = MOOD_LINES.get( tag );
				return new Order( lines[ rand.nextInt( lines.length ) ], accepts, seconds, bonus );
			}
		}
		return random( data, rand );                           // 맞는 태그가 하나도 없으면 보통 주문
	}

	public static ArrayList<Recipe> byTag( ArrayList<Recipe> menu, String tag )
	{
		ArrayList<Recipe> list = new ArrayList<>();
		for ( Recipe r : menu )
			if ( r.hasTag( tag ) )
				list.add( r );
		return list;
	}
}
