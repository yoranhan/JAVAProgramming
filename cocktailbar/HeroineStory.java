package cocktailbar;

import java.util.ArrayList;

// ===================================================================
//  여주인공 "서하" 이야기 (엔딩 B : 결혼 엔딩)
// ===================================================================
//  3일차에 처음 오고, 그 뒤로는 3~4일마다 무작위로 찾아온다. 모두 10번. (70일차까지)
//  한 번 올 때의 흐름
//   1) 대화 (intro)                    -> 대화창에 초상화가 크게 나온다
//   2) 선택지 (question / options)      -> 맞는 대답이면 호감도 +5, 틀리면 -2
//   3) 대답에 따른 반응 + 칵테일 주문    -> 시간 제한 없음
//   4) 칵테일 결과                      -> 만족 +5, 보통 +2, 불만 -3
//                                         + 평판 보너스 (4.5 이상 +2, 4.0 이상 +1, 3.0 미만 -1)
//  한 번 최대 +12, 10번이면 최대 120. 호감도 100을 채우면 그날 영업이 끝난 뒤 엔딩 B!
//
//  대사 앞의 "서하|" "나|" 는 말하는 사람이다. ("나" = 주인공 바텐더, "" = 해설)
//  주문 규칙(rule) : 두루뭉술한 주문의 기준
//   "TAG:상큼"   -> 상큼 태그가 있는 지금 메뉴는 모두 정답
//                   (그 태그의 술이 아직 해금 안 됐으면 지금 만들 수 있는 칵테일 아무거나 정답)
//   "LAST"       -> 지난번에 준 칵테일 (기억 못 하면 상큼한 것)
//   "FIRST"      -> 처음 만난 날 준 칵테일 (기억 못 하면 상큼한 것)
public class HeroineStory
{
	public static final int VISIT_COUNT = 10;

	public static class Visit
	{
		public final String[] intro;
		public final String question;
		public final String[] options;
		public final int correct;
		public final String[] good, bad;          // 선택지 반응
		public final String orderLine;            // 칵테일 주문 대사
		public final String rule;                 // 주문 규칙
		public final String[] drinkGood, drinkNormal, drinkBad;

		Visit( String[] intro, String question, String[] options, int correct, String[] good, String[] bad,
		       String orderLine, String rule, String[] drinkGood, String[] drinkNormal, String[] drinkBad )
		{
			this.intro = intro; this.question = question; this.options = options; this.correct = correct;
			this.good = good; this.bad = bad; this.orderLine = orderLine; this.rule = rule;
			this.drinkGood = drinkGood; this.drinkNormal = drinkNormal; this.drinkBad = drinkBad;
		}

		// 이번 주문의 정답 목록
		public ArrayList<Recipe> accepts( GameData data )
		{
			ArrayList<Recipe> menu = Recipe.available( data );
			ArrayList<Recipe> list = new ArrayList<>();
			if ( rule.equals( "FIRST" ) && data.heroineFirst != null ) list.add( data.heroineFirst );
			else if ( rule.equals( "LAST" ) && data.heroineLast != null ) list.add( data.heroineLast );
			else if ( rule.startsWith( "TAG:" ) ) list = Order.byTag( menu, rule.substring( 4 ) );
			if ( list.isEmpty() ) list = Order.byTag( menu, "상큼" );   // 기억할 술이 없으면 상큼한 것
			if ( list.isEmpty() ) list = menu;                         // 그것도 없으면 아무거나
			return list;
		}
	}

	// 마지막 방문 뒤에도 호감도가 모자라면 나오는 작별 대사
	public static final String[] FAREWELL = {
		"서하|그동안 정말 고마웠어요. 이 가게, 잊지 않을게요.",
		"서하|…잘 지내요.",
		"|그녀는 그렇게 떠났다. 가게에는 다시 비 냄새만 남았다."
	};

	private static final Visit[] VISITS = {
		// 1회 (3일차) 첫 만남
		new Visit(
			new String[] { "서하|(딸랑) …저, 아직 영업하시나요?", "서하|갑자기 비가 쏟아져서요. 잠깐 쉬어 가도 될까요?" },
			"흠뻑 젖은 손님이다. 뭐라고 할까?",
			new String[] { "어서 오세요. 수건부터 드릴게요.", "젖은 채로 앉으시면 곤란한데요.", "비 그칠 때까지만 계세요." }, 0,
			new String[] { "서하|…감사해요. 따뜻한 가게네요." },
			new String[] { "서하|아… 죄송해요. 금방 마시고 갈게요." },
			"서하|기분 전환이 되는… 상큼한 걸로 한 잔 부탁드려요.", "TAG:상큼",
			new String[] { "서하|와… 비 오는 날이 조금 좋아졌어요.", "서하|저는 서하예요. 또 와도 되죠?" },
			new String[] { "서하|음, 나쁘지 않네요. 고마워요.", "서하|저는 서하예요." },
			new String[] { "서하|…제가 말한 거랑은 좀 다르네요." } ),

		// 2회 스케치북
		new Visit(
			new String[] { "서하|안녕하세요! 저 기억하세요? 비 오던 날…", "서하|오늘은 비 안 맞고 왔어요. 헤헤." },
			"그녀가 스케치북을 꼭 안고 있다.",
			new String[] { "가게에서 그림 그리시면 안 돼요.", "그림 그리세요? 보여 주실 수 있어요?", "그거 비싸 보이네요." }, 1,
			new String[] { "서하|부끄러운데… 이 가게를 그려 봤어요.", "나|…예쁘네요. 여기가 이렇게 따뜻해 보였어요?" },
			new String[] { "서하|아… 네. 넣어 둘게요." },
			"서하|지난번에 주셨던 거, 그거 또 마시고 싶어요.", "LAST",
			new String[] { "서하|맞아요, 이 맛! 기억해 주셨네요." },
			new String[] { "서하|비슷한데… 뭔가 다른 것 같기도?" },
			new String[] { "서하|어… 이건 지난번이랑 다른데요?" } ),

		// 3회 공모전 낙선
		new Visit(
			new String[] { "서하|……", "서하|공모전, 떨어졌어요. 이번엔 정말 자신 있었는데." },
			"풀이 죽은 그녀에게 뭐라고 할까?",
			new String[] { "원래 그런 거 다들 떨어져요.", "그럼 이제 그림 그만두는 거예요?", "다음엔 꼭 될 거예요. 그 그림, 저는 좋았어요." }, 2,
			new String[] { "서하|…고마워요. 그 말이 듣고 싶었나 봐요." },
			new String[] { "서하|…그렇죠. 제가 괜히 말했네요." },
			"서하|오늘은… 좀 독한 걸로 주세요.", "TAG:독함",
			new String[] { "서하|크… 써요. 근데 속이 좀 풀리네요." },
			new String[] { "서하|생각보다 순하네요. 그래도 고마워요." },
			new String[] { "서하|이건… 오늘 기분이랑 안 맞아요." } ),

		// 4회 바다
		new Visit(
			new String[] { "서하|요즘 바다 그림을 그리고 있어요.", "서하|근데 바다를 본 지 너무 오래돼서 색이 기억이 안 나요." },
			"그녀가 바다 이야기를 한다.",
			new String[] { "언젠가 같이 바다 보러 가요.", "사진 보고 그리면 되잖아요.", "바다는 다 똑같이 파랗죠 뭐." }, 0,
			new String[] { "서하|…정말요? 약속한 거예요!" },
			new String[] { "서하|하긴… 그렇네요." },
			"서하|바다처럼 새파란 칵테일, 있을까요?", "TAG:파랑",
			new String[] { "서하|이 색이에요! 그림에 꼭 담고 싶어요." },
			new String[] { "서하|음… 바다라기엔 조금 아쉽네요." },
			new String[] { "서하|이건 바다 색이 아닌걸요." } ),

		// 5회 생일
		new Visit(
			new String[] { "서하|사실 오늘… 제 생일이에요.", "서하|친구들은 다 바빠서, 그냥 여기 오고 싶었어요." },
			"생일이라는 그녀에게",
			new String[] { "아, 그렇군요.", "생일 축하해요! 오늘 한 잔은 제가 살게요.", "생일인데 혼자 오셨어요?" }, 1,
			new String[] { "서하|에이, 그러지 않으셔도 되는데… 고마워요." },
			new String[] { "서하|…네. 그냥 그렇다고요." },
			"서하|노을처럼 붉은 칵테일로 축하해 주실래요?", "TAG:붉은",
			new String[] { "서하|예뻐라… 올해 받은 선물 중에 제일 좋아요." },
			new String[] { "서하|고마워요. 색이 조금 아쉽지만요." },
			new String[] { "서하|…생일인데 좀 아쉽네요." } ),

		// 6회 밤샘 작업
		new Visit(
			new String[] { "서하|하아… 전시 준비 때문에 사흘째 밤샘이에요.", "서하|여기 앉아 있으면 잠이 쏟아질 것 같아요." },
			"꾸벅꾸벅 조는 그녀",
			new String[] { "그럼 집에 가서 주무세요.", "밤샘은 원래 다들 해요.", "무리하지 말아요. 건강이 먼저예요." }, 2,
			new String[] { "서하|…네. 그 말, 엄마 같아요. 헤헤." },
			new String[] { "서하|…쫓아내시는 거예요?" },
			"서하|그래도 오늘은 버텨야 해요. 잠이 확 깨는 걸로!", "TAG:커피",
			new String[] { "서하|으아, 눈이 번쩍 떠졌어요! 오늘 밤 끝낼 수 있겠어요." },
			new String[] { "서하|음… 아직 졸려요." },
			new String[] { "서하|이거 마시면 더 졸릴 것 같은데요…" } ),

		// 7회 첫 만남의 기억
		new Visit(
			new String[] { "서하|여기 처음 왔던 날 기억나요?", "서하|그날 비를 맞길 정말 잘했다고 생각해요." },
			"그녀가 웃으며 묻는다.",
			new String[] { "그럼요. 흠뻑 젖어서 들어왔었죠.", "글쎄요, 손님이 많아서…", "비 오는 날은 장사가 안 돼서 싫어요." }, 0,
			new String[] { "서하|기억하고 있었구나… 다행이다." },
			new String[] { "서하|아… 기억 안 나시는구나." },
			"서하|그날 처음 마셨던 칵테일, 다시 마셔 보고 싶어요.", "FIRST",
			new String[] { "서하|이 맛… 그날이랑 똑같아요." },
			new String[] { "서하|비슷한데, 그날이랑은 조금 달라요." },
			new String[] { "서하|…그날 마신 건 이게 아니었어요." } ),

		// 8회 전시회 소식
		new Visit(
			new String[] { "서하|저, 저 소식 있어요!", "서하|전시회가 열리게 됐어요! 제 그림이 처음으로 걸려요!" },
			"들뜬 그녀에게",
			new String[] { "오, 잘됐네요. 이제 바쁘시겠네요.", "정말 축하해요! 꼭 보러 갈게요.", "그림으로 돈은 벌 수 있어요?" }, 1,
			new String[] { "서하|꼭이요! 제일 좋은 자리 비워 둘게요." },
			new String[] { "서하|…네, 뭐." },
			"서하|톡톡 터지는 걸로 축하해 주세요!", "TAG:탄산",
			new String[] { "서하|짠! 오늘은 정말 최고의 날이에요." },
			new String[] { "서하|고마워요! 조금 김이 빠진 것 같지만요." },
			new String[] { "서하|축하주라기엔… 좀 아쉽네요." } ),

		// 9회 전시회 다녀온 뒤
		new Visit(
			new String[] { "서하|전시회 와 줘서 고마웠어요.", "서하|제 그림 앞에 오래 서 있는 거, 다 봤어요." },
			"그녀가 수줍게 묻는다. \"제 그림 중에 뭐가 제일 좋았어요?\"",
			new String[] { "제일 비싼 그림이요.", "이 가게를 그린 그림이요. 서하 씨가 보는 세상이 따뜻해서요.", "솔직히 잘 모르겠어요." }, 1,
			new String[] { "서하|…그건 당신을 그린 거나 마찬가지예요.", "나|(얼굴이 뜨거워진다…)" },
			new String[] { "서하|하하… 그렇구나." },
			"서하|오늘은 달콤한 걸로 주세요. 그런 기분이에요.", "TAG:달콤",
			new String[] { "서하|달다… 오늘은 모든 게 달콤하네요." },
			new String[] { "서하|음, 조금 덜 달아요. 그래도 좋아요." },
			new String[] { "서하|어… 생각했던 맛이 아니에요." } ),

		// 10회 마지막 방문
		new Visit(
			new String[] { "서하|…오늘은 할 말이 있어서 왔어요.", "서하|파리에 있는 미술 학교에서 연락이 왔어요. 1년 동안이요.",
			               "서하|가고 싶은데… 여기를 떠나는 게 무서워요." },
			"그녀의 눈이 흔들린다.",
			new String[] { "가지...가지 마요.", "알아서 결정하세요.", "가요. 기다릴게요. 돌아올 자리는 늘 여기 있어요." }, 2,
			new String[] { "서하|…정말, 기다려 줄 거예요?", "나|약속해요. 처음 그날처럼, 여기 있을게요." },
			new String[] { "서하|……그렇구나." },
			"서하|우리가 처음 만난 날, 그 칵테일로 주세요.", "FIRST",
			new String[] { "서하|이 맛을 기억할게요. 꼭 돌아올게요." },
			new String[] { "서하|고마워요… 잊지 않을게요." },
			new String[] { "서하|……이건 그날 술이 아니네요." } ),
	};

	public static Visit get( int index )
	{
		return VISITS[ Math.min( index, VISITS.length - 1 ) ];
	}
}
