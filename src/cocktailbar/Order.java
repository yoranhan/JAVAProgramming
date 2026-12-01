package cocktailbar;   // 이 파일이 cocktailbar 패키지에 속한다는 선언

import java.util.ArrayList;   // 목록(ArrayList)
import java.util.HashMap;   // 태그 -> 대사 를 저장하는 맵(HashMap)
import java.util.Random;   // 무작위 수(Random)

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
public class Order   // 손님 주문 한 건
{
	public final String text;                  // 손님이 하는 말
	public final ArrayList<Recipe> accepts;    // 정답 목록
	public final double timeLimit;             // 술 만드는 제한 시간(초). 0 이하면 시간 제한 없음
	public final double bonus;                 // 만족했을 때 돈 배율 (변칙 손님만 1보다 큼)

	// 생성자 (변칙 손님용 : 보너스 배율까지 받음)
	public Order( String text, ArrayList<Recipe> accepts, double timeLimit, double bonus )
	{
		this.text = text;   // 주문 대사 저장
		this.accepts = accepts;   // 정답 목록 저장
		this.timeLimit = timeLimit;   // 제한 시간 저장
		this.bonus = bonus;   // 보너스 배율 저장
	}

	// 생성자 (보통 손님용 : 보너스 없음, 생성자 오버로딩)
	public Order( String text, ArrayList<Recipe> accepts, double timeLimit )
	{
		this( text, accepts, timeLimit, 1.0 );   // 보너스 1.0 으로 위 생성자를 부름
	}

	// ------------------------------------------------------------------
	//  채점 : 만든 술 + 고른 잔 -> 만족 / 보통 / 불만
	//   만족 : 정답 칵테일 + 정답 잔
	//   보통 : 정답 칵테일인데 잔이 틀림  또는  재료가 딱 1개만 틀리고 잔은 맞음
	//   불만 : 그 밖의 모든 경우
	// ------------------------------------------------------------------
	public Reaction judge( Mix mix, Glass glass )   // 만든 술과 고른 잔으로 반응을 정하는 메소드 (채점)
	{
		Recipe made = mix.findRecipe();   // 셰이커 재료와 똑같은 레시피 찾기
		if ( made != null && accepts.contains( made ) )   // 정답 칵테일을 정확히 만들었으면
			return glass == made.glass ? Reaction.GOOD : Reaction.NORMAL;   // 잔까지 맞으면 만족, 잔이 틀리면 보통
		for ( Recipe r : accepts )   // 정답 칵테일들 중에서
			if ( r.distance( mix ) <= 1 && glass == r.glass )   // 재료가 1개만 다르고 잔이 맞으면
				return Reaction.NORMAL;   // 보통
		return Reaction.BAD;   // 나머지는 불만
	}

	// 돈 계산에 쓸 칵테일 (만든 것이 정답이면 그것, 아니면 주문한 것)
	public Recipe priceRecipe( Mix mix )   // 돈 계산에 쓸 칵테일을 고르는 메소드
	{
		Recipe made = mix.findRecipe();   // 만든 술이 무엇인지
		if ( made != null && accepts.contains( made ) ) return made;   // 정답을 만들었으면 그 칵테일 가격
		return accepts.get( 0 );   // 아니면 주문한 첫 번째 칵테일 가격
	}

	// ==================================================================
	//  주문 만들기
	// ==================================================================
	private static final String[] NAME_TEMPLATES = {   // 칵테일 이름으로 주문하는 대사 틀 (%s 자리에 이름이 들어감)
		"%s 한 잔 주세요.", "%s, 되나요?", "음… 오늘은 %s 마실래요.", "%s 부탁해요!", "여기 %s 하나요."   // 대사 5가지
	};
	private static final String[] PARTS_TEMPLATES = {   // 재료로 주문하는 대사 틀 (%s 자리에 재료 이름들이 들어감)
		"%s 들어간 걸로 한 잔 주세요.", "%s 섞어서 만들어 줄래요?", "음… %s 넣은 거요. 이름이 기억이 안 나네."
	};

	// 기분(태그)별 대사. 태그가 같은 칵테일이면 모두 정답
	private static final HashMap<String, String[]> MOOD_LINES = new HashMap<>();   // 태그 -> 기분 대사들 (변칙 손님용)
	static {   // 클래스가 처음 쓰일 때 한 번만 실행되는 static 블록
		// 탄산 태그 대사
		MOOD_LINES.put( "탄산", new String[] { "오늘 너무 덥네요… 톡 쏘는 시원한 거 하나요.", "목이 칼칼해요. 탄산 들어간 걸로!" } );
		// 상큼 태그 대사
		MOOD_LINES.put( "상큼", new String[] { "새콤한 걸로 기분 전환하고 싶어요.", "입안이 개운해지는 상큼한 거 주세요." } );
		// 달콤 태그 대사
		MOOD_LINES.put( "달콤", new String[] { "오늘 하루 너무 썼어요… 달달한 걸로 부탁해요.", "단 게 당기네요. 달콤한 거 있나요?" } );
		// 독함 태그 대사
		MOOD_LINES.put( "독함", new String[] { "일이 하나도 안 풀렸어… 독한 걸로 줘요.", "오늘은 세게 마시고 싶네요." } );
		// 깔끔 태그 대사
		MOOD_LINES.put( "깔끔", new String[] { "군더더기 없이 깔끔한 한 잔이요.", "복잡한 거 말고, 깔끔한 걸로요." } );
		// 쌉쌀 태그 대사
		MOOD_LINES.put( "쌉쌀", new String[] { "달지 않고 쌉쌀한 거 좋아해요.", "어른의 맛… 쌉싸름한 걸로요." } );
		// 붉은 태그 대사
		MOOD_LINES.put( "붉은", new String[] { "노을처럼 붉은 색 칵테일 있나요?", "오늘은 빨간 걸로 마시고 싶어요." } );
		// 열대 태그 대사
		MOOD_LINES.put( "열대", new String[] { "휴가 가고 싶다… 바닷가 느낌 나는 거!", "열대 과일 느낌 나는 걸로요." } );
		// 파랑 태그 대사
		MOOD_LINES.put( "파랑", new String[] { "바다처럼 파란 걸로 주세요.", "파란색 칵테일, 그거 예쁘던데." } );
		// 커피 태그 대사
		MOOD_LINES.put( "커피", new String[] { "졸려 죽겠어요… 정신 번쩍 드는 거 없나요?", "커피 들어간 칵테일도 있어요?" } );
	}

	// 보통 손님의 주문 (이름 또는 재료). 제한 시간 30초
	public static Order random( GameData data, Random rand )   // 보통 손님 주문을 무작위로 만드는 메소드
	{
		ArrayList<Recipe> menu = Recipe.available( data );   // 해금된 술로 만들 수 있는 메뉴
		Recipe pick = menu.get( rand.nextInt( menu.size() ) );   // 그중 하나를 무작위로 고름
		ArrayList<Recipe> accepts = new ArrayList<>();   // 정답 목록
		String text;   // 주문 대사

		if ( data.day < 4 || rand.nextInt( 100 ) < 65 ) {   // 3일차까지는 항상, 그 뒤엔 65% 확률로 이름 주문
			// 이름 주문
			// 대사 틀 중 하나에 칵테일 이름을 넣음
			text = String.format( NAME_TEMPLATES[ rand.nextInt( NAME_TEMPLATES.length ) ], pick.name );
			accepts.add( pick );   // 정답은 그 칵테일 하나
		} else {   // 나머지 35% 는 재료 주문
			// 재료 주문 : 재료 이름만 말한다 (개수는 레시피를 보고 맞춰야 함)
			StringBuilder sb = new StringBuilder();   // 재료 이름을 이어 붙일 곳
			for ( Ingredient ing : pick.parts().keySet() ) {   // 고른 칵테일의 재료를 하나씩
				if ( sb.length() > 0 ) sb.append( ", " );   // 두 번째부터는 앞에 쉼표
				sb.append( ing.name );   // 재료 이름 붙이기
			}
			// 대사 틀 중 하나에 재료 이름들을 넣음
			text = String.format( PARTS_TEMPLATES[ rand.nextInt( PARTS_TEMPLATES.length ) ], sb );
			for ( Recipe r : menu )                      // 같은 재료 조합을 쓰는 메뉴는 모두 정답
				if ( r.parts().keySet().equals( pick.parts().keySet() ) )   // 재료 종류가 똑같으면
					accepts.add( r );   // 정답 목록에 추가
		}
		return new Order( text, accepts, GameData.MAKE_TIME );   // 제한 시간 30초짜리 주문을 만들어 돌려줌
	}

	// 변칙 손님(수상한 손님)의 주문 : 기분 주문 + 10~30초 무작위 + 보너스
	public static Order mystery( GameData data, Random rand )   // 수상한(변칙) 손님 주문을 만드는 메소드
	{
		ArrayList<Recipe> menu = Recipe.available( data );   // 만들 수 있는 메뉴
		ArrayList<String> tags = new ArrayList<>( MOOD_LINES.keySet() );   // 기분 대사가 있는 태그 목록
		int seconds = 10 + rand.nextInt( 21 );                 // 10 ~ 30초
		double bonus = 1.3 + ( 30 - seconds ) * 0.035;          // 30초 -> ×1.3,  10초 -> ×2.0
		for ( int tries = 0; tries < 30; tries++ ) {   // 최대 30번 시도
			String tag = tags.get( rand.nextInt( tags.size() ) );   // 태그 하나를 무작위로 고름
			ArrayList<Recipe> accepts = byTag( menu, tag );   // 그 태그가 있는 메뉴
			if ( !accepts.isEmpty() ) {   // 하나라도 있으면
				String[] lines = MOOD_LINES.get( tag );   // 그 태그의 기분 대사들
				// 대사 하나를 골라 주문을 만들어 돌려줌
				return new Order( lines[ rand.nextInt( lines.length ) ], accepts, seconds, bonus );
			}
		}
		return random( data, rand );                           // 맞는 태그가 하나도 없으면 보통 주문
	}

	// 메뉴 중에서 태그가 있는 칵테일만 골라내는 메소드 (HeroineStory 도 씀)
	public static ArrayList<Recipe> byTag( ArrayList<Recipe> menu, String tag )
	{
		ArrayList<Recipe> list = new ArrayList<>();   // 결과 목록
		for ( Recipe r : menu )   // 메뉴를 하나씩
			if ( r.hasTag( tag ) )   // 태그가 있으면
				list.add( r );   // 추가
		return list;   // 목록을 돌려줌
	}
}
