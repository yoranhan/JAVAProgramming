package cocktailbar;   // 이 파일이 cocktailbar 패키지에 속한다는 선언

import java.awt.*;   // Rectangle, Color, Composite 같은 AWT 클래스
import java.awt.image.BufferedImage;   // 그림 한 장
import java.util.ArrayList;   // 목록(ArrayList)
import java.util.Arrays;   // 배열 도우미(Arrays : 복사, 목록 변환)
import java.util.Random;   // 무작위 수(Random)

// ===================================================================
//  주문 받는 화면 (바)  -  참고 그림 3번
// ===================================================================
//  하루의 흐름 (state 로 관리)
//   INTRO    : "N일차" 안내
//   WALK_IN  : 손님이 왼쪽에서 뚜벅뚜벅 걸어와 가운데 앉는다
//   TALK     : 대사 여러 줄 (여주인공 이야기)
//   CHOICE   : 선택지 (여주인공 이야기)
//   ORDER    : 주문 대사 + [만들러 가기] 버튼 -> 제조 화면 (제한 시간은 제조 화면에서만 흐른다)
//   SERVED   : 만든 술이 카운터에 놓이고 손님이 마신다
//   REACT    : 만족/보통/불만 말풍선 + 돈
//   LEAVE    : 손님이 오른쪽으로 나간다 -> 다음 손님
//   DAY_END  : 손님을 다 받으면 영업 종료 -> 결산 화면
public class BarPanel extends ViewPanel   // 바(주문 받는) 화면. ViewPanel 을 상속함
{
	// 바 화면 상태 : 시작 안내 / 걸어옴 / 대화 / 선택지 / 주문 / 서빙 / 반응 / 나감 / 하루 끝
	private enum State { INTRO, WALK_IN, TALK, CHOICE, ORDER, SERVED, REACT, LEAVE, DAY_END }

	// 배경 그림(bar.png) 안의 나무 간판 위치. 여기에 가게 이름을 새긴다 (참고 그림의 나무판)
	public static final Rectangle SIGN = new Rectangle( 490, 102, 306, 60 );   // 가운데 걸린 간판 자리

	private static final int MYSTERY_FROM_DAY = 4;      // 수상한(변칙) 손님은 4일차부터
	private static final int MYSTERY_PERCENT = 20;      // 손님 한 명이 수상한 손님일 확률

	// 만족 반응 대사들
	private static final String[] GOOD_LINES = { "최고예요! 딱 원하던 맛이에요.", "와, 여기 단골 해야겠네요!", "완벽해요. 팁 두고 갈게요." };
	// 보통 반응 대사들
	private static final String[] NORMAL_LINES = { "음… 나쁘진 않네요.", "조금 아쉽지만 마실 만해요.", "제가 원한 거랑 살짝 다른데…" };
	// 불만 반응 대사들
	private static final String[] BAD_LINES = { "이게 뭐예요? 주문한 거랑 전혀 달라요!", "…이건 돈 못 내겠어요.", "다신 안 올래요." };

	private final ArrayList<Customer> queue = new ArrayList<>();   // 오늘 남은 손님들
	private Customer cur;                                           // 지금 손님
	private int served, total;   // 오늘 서빙한 손님 수, 오늘 전체 손님 수
	private State state = State.INTRO, afterTalk;   // 지금 상태, 대화가 끝난 뒤 넘어갈 상태
	private int frames;                                             // 지금 상태가 된 뒤 지난 프레임

	private final DialogueBox dlg = new DialogueBox();   // 대화창
	private final ChoiceBox choice = new ChoiceBox();   // 서하 선택지 창
	private String[] talk = {};   // 지금 진행 중인 대사들
	private int talkIndex;   // 몇 번째 대사인지
	private HeroineStory.Visit visit;   // 서하 이번 방문 내용

	// 서빙한 술 정보
	private BufferedImage drinkImage;   // 서빙한 술 그림
	private String drinkName = "";   // 서빙한 술 이름
	private Recipe madeRecipe;   // 만든 술의 레시피 (모르는 술이면 null)
	private Reaction reaction;   // 손님 반응
	private long pay;   // 받을 돈

	// 화면 위쪽에 잠깐 떠오르는 글씨 (+12,000원 같은 것)
	private String popup = "";   // 위쪽에 떠오르는 알림 글 (돈, 호감도)
	private Color popupColor = Color.WHITE;   // 알림 색
	private int popupFrames;   // 알림이 남은 시간

	private String newMenu = "";   // 오늘 아침 새 메뉴 안내
	private boolean heroineToday;   // 오늘 서하가 오는 날인지
	private final Random rand = new Random();   // 무작위 수 만드는 도구
	private final Rectangle makeButton = new Rectangle( 1000, 380, 240, 58 );   // "만들러 가기" 버튼

	// [영업 종료] 버튼 : 남은 손님을 돌려보내고 바로 결산으로 간다
	private final Rectangle endButton = new Rectangle( 1110, 64, 150, 40 );   // "영업 종료" 버튼
	private final ChoiceBox endChoice = new ChoiceBox();   // "영업을 마칠까요?" 선택지 창
	private boolean askingEnd;   // 영업 종료를 묻는 중인지

	public BarPanel( Game game )   // 생성자
	{
		super( game );   // 부모(ViewPanel) 생성자
	}

	// ==================================================================
	//  하루 시작 : 오늘 올 손님들을 줄 세운다
	// ==================================================================
	public void beginDay()   // 하루를 준비하는 메소드 (Game.startDay 가 부름)
	{
		GameData d = game.data();   // 게임 데이터
		d.resetToday();   // 오늘 기록 초기화
		queue.clear();   // 손님 줄 비우기

		// 일반 손님 + 가끔 수상한(변칙) 손님
		for ( int i = 0; i < d.customersToday(); i++ ) {   // 오늘 손님 수만큼
			// 4일차부터 20% 확률로 수상한 손님
			boolean mystery = d.day >= MYSTERY_FROM_DAY && rand.nextInt( 100 ) < MYSTERY_PERCENT;
			// 수상한 손님 또는 보통 손님 4종 중 하나를 줄에 세움
			queue.add( new Customer( mystery ? Customer.Type.MYSTERY : Customer.Type.random( rand ) ) );
		}
		// 여주인공 : 오는 날이면 "마지막" 손님으로 온다. 그리고 다음 방문 날(3~4일 뒤)을 정해 둔다
		heroineToday = d.isHeroineDay();   // 오늘 서하가 오는 날인지
		if ( heroineToday ) {   // 오는 날이면
			queue.add( new Customer( Customer.Type.HEROINE ) );   // 서하를 줄 맨 뒤에 세움
			d.scheduleNextHeroine( rand );   // 다음 방문 날짜를 미리 정함
		}
		total = queue.size();   // 오늘 전체 손님 수
		served = 0;   // 서빙 수 0

		newMenu = d.newMenuNote;        // 어제 해금한 술의 새 메뉴 안내
		d.newMenuNote = "";   // 안내를 가져왔으니 데이터에서는 지움

		cur = null;   // 지금 손님 없음
		drinkImage = null;   // 술 그림 없음
		reaction = null;   // 반응 없음
		setState( State.INTRO );   // 시작 안내부터
	}

	private void setState( State s )   // 상태를 바꾸는 메소드
	{
		state = s;   // 상태 저장
		frames = 0;   // 상태 시간 초기화
	}

	private void nextCustomer()   // 다음 손님을 부르는 메소드
	{
		if ( cur != null ) served++;   // 방금 손님이 있었으면 서빙 수 +1
		drinkImage = null;   // 술 그림 지우기
		reaction = null;   // 반응 지우기
		if ( queue.isEmpty() ) {   // 줄이 비었으면
			cur = null;   // 지금 손님 없음
			setState( State.DAY_END );   // 하루 끝 상태로
			return;   // 끝
		}
		cur = queue.remove( 0 );   // 줄 맨 앞 손님을 꺼냄
		setState( State.WALK_IN );   // 걸어오는 상태로
	}

	// 손님이 자리에 앉았을 때
	private void seated()   // 손님이 자리에 앉았을 때
	{
		GameData d = game.data();   // 게임 데이터
		if ( cur.isHeroine() ) {   // 서하면
			// 여주인공 : 대화 -> 선택지
			visit = HeroineStory.get( d.heroineVisit );   // 이번 방문 이야기를 꺼냄
			choice.set( visit.question, visit.options, null );   // 선택지 창을 미리 준비
			startTalk( visit.intro, State.CHOICE );   // 들어오는 대사 -> 끝나면 선택지
			return;   // 끝
		}
		// 일반 손님은 바로 주문 (수상한 손님은 기분 주문)
		// 수상한 손님이면 기분 주문, 아니면 보통 주문
		cur.order = cur.type == Customer.Type.MYSTERY ? Order.mystery( d, rand ) : Order.random( d, rand );
		dlg.say( cur.type.name, null, cur.order.text );   // 대화창에 주문 대사 (얼굴 없음)
		setState( State.ORDER );   // 주문 상태로
	}

	// ------------------------------------------------------------------
	//  대사 여러 줄 보여 주기. 다 끝나면 after 상태로
	// ------------------------------------------------------------------
	private void startTalk( String[] lines, State after )   // 여러 줄 대사를 시작하는 메소드
	{
		talk = lines;   // 대사들 저장
		talkIndex = 0;   // 첫 대사부터
		afterTalk = after;   // 끝나면 넘어갈 상태 저장
		dlg.sayLine( lines[ 0 ] );   // 첫 대사 보여 주기
		setState( State.TALK );   // 대화 상태로
	}

	private void nextLine()   // 다음 대사로 넘기는 메소드 (클릭하면 불림)
	{
		if ( !dlg.isDone() ) {          // 글자가 아직 나오는 중이면 한 번에 다 보여 주기
			dlg.finish();   // 바로 다 보여 주고
			return;   // 이번 클릭은 여기까지
		}
		talkIndex++;   // 다음 대사 번호
		if ( talkIndex < talk.length )   // 대사가 남았으면
			dlg.sayLine( talk[ talkIndex ] );   // 다음 대사 보여 주기
		else   // 다 끝났으면
			setState( afterTalk );      // 마지막 대사는 화면에 그대로 남는다 (주문 대사 등)
	}

	// 여주인공 선택지를 골랐을 때
	private void chooseAnswer( int i )   // 서하 선택지를 골랐을 때
	{
		GameData d = game.data();   // 게임 데이터
		boolean ok = ( i == visit.correct );   // 맞는 보기인지
		d.addAffection( ok ? 5 : -2 );   // 맞으면 호감도 +5, 틀리면 -2
		// 호감도 알림 (맞으면 분홍, 틀리면 회색)
		showPopup( ok ? "♥ 호감도 +5" : "♥ 호감도 -2", ok ? UI.PINK : new Color( 170, 170, 190 ) );

		// 대답에 대한 반응 + 주문 대사
		String[] reply = ok ? visit.good : visit.bad;   // 맞았는지에 따른 반응 대사
		String[] lines = Arrays.copyOf( reply, reply.length + 1 );   // 반응 대사 뒤에 한 칸 더 늘린 배열을 만듦
		lines[ reply.length ] = visit.orderLine;   // 마지막 칸에 주문 대사를 붙임

		// 주문 대사에서 "서하|" 를 뺀 글만
		String orderText = visit.orderLine.substring( visit.orderLine.indexOf( '|' ) + 1 );
		cur.order = new Order( orderText, visit.accepts( d ), 0 );   // 0 = 시간 제한 없음
		startTalk( lines, State.ORDER );   // 반응 + 주문 대사 -> 끝나면 주문 상태
	}

	// ==================================================================
	//  제한 시간 : 술을 만드는 동안(제조 화면)만 흐른다. Game 이 매 프레임 불러 준다
	// ==================================================================
	public void tickPatience()   // 손님 제한 시간을 줄이는 메소드 (MakePanel.update 가 매 프레임 부름)
	{
		// 주문 상태가 아니거나, 손님/주문이 없거나, 시간 제한이 없으면
		if ( state != State.ORDER || cur == null || cur.order == null || cur.order.timeLimit <= 0 )
			return;   // 아무것도 안 함
		cur.timeLeft -= 1 / 60.0;   // 1/60초 줄이기
		if ( cur.timeLeft <= 0 )   // 시간이 다 되면
			timeout();   // 시간 초과 처리
	}

	private void timeout()   // 시간 초과 처리
	{
		GameData d = game.data();   // 게임 데이터
		reaction = Reaction.BAD;   // 반응은 불만
		d.addRating( reaction );   // 평판에 불만 반영
		drinkImage = null;   // 술 그림 없음
		dlg.say( cur.type.name, null, "너무 늦잖아요! 그냥 갈게요." );   // 손님 대사
		showPopup( "시간 초과!  평판 하락", UI.RED );   // 알림
		setState( State.REACT );   // 반응 상태로
		game.make.abort();   // 제조 화면을 처음 상태로 돌려놓음
		game.timeoutInMake();           // 제조 화면에서 바 화면으로 끌려 나온다
	}

	// ==================================================================
	//  서빙 : 제조 화면에서 다 만든 술을 받는다
	// ==================================================================
	public void receiveDrink( Mix mix, Glass glass )   // 서빙받은 술을 처리하는 메소드 (Game.serve 가 부름)
	{
		madeRecipe = mix.findRecipe();   // 만든 술이 어떤 레시피인지
		if ( madeRecipe != null ) {   // 레시피가 있으면
			drinkImage = UI.image( madeRecipe.drinkImage( glass ) );   // 그 칵테일 + 잔 그림
			drinkName = madeRecipe.name;   // 이름
		} else {   // 모르는 술이면
			// 레시피에 없는 조합 = 알 수 없는 술 -> 가장 비슷한 술 그림을 모자이크 처리
			drinkImage = UI.mosaic( mix.closest().drinkImage( glass ), 10 );   // 가장 비슷한 칵테일 그림을 모자이크로
			drinkName = "알 수 없는 술";   // "알 수 없는 술"
		}
		reaction = cur.order.judge( mix, glass );   // 채점 (만족 / 보통 / 불만)
		// 받을 돈 계산 (가격 기준 칵테일, 반응, 보너스)
		pay = game.data().payment( cur.order.priceRecipe( mix ), reaction, cur.order.bonus );
		setState( State.SERVED );   // 서빙(마시는 연출) 상태로
	}

	// 손님이 다 마신 뒤 : 평판, 돈, (여주인공이면 호감도) 반영
	private void applyResult()   // 마시는 연출이 끝나면 결과를 반영하는 메소드
	{
		GameData d = game.data();   // 게임 데이터
		d.addRating( reaction );   // 평판에 반응 반영
		d.money += pay;   // 돈 더하기
		d.todayEarn += pay;   // 오늘 매출 더하기

		if ( !cur.isHeroine() ) {   // 보통 손님이면
			// 반응에 맞는 대사 목록
			String[] lines = reaction == Reaction.GOOD ? GOOD_LINES : reaction == Reaction.NORMAL ? NORMAL_LINES : BAD_LINES;
			dlg.say( cur.type.name, null, lines[ rand.nextInt( lines.length ) ] );   // 그중 하나를 대화창에
			String bonusText = reaction == Reaction.GOOD && cur.order.bonus > 1   // 만족이고 보너스가 있으면
			                   // 보너스 안내 글 (아니면 빈 글)
			                   ? String.format( "  (변칙 손님 보너스 ×%.2f)", cur.order.bonus ) : "";
			// 돈 알림 (0원이면 빨간색)
			showPopup( pay > 0 ? "+" + UI.won( pay ) + bonusText : "0원 …", pay > 0 ? UI.GOLD : UI.RED );
			setState( State.REACT );   // 반응 상태로
			return;   // 끝 (아래는 서하 전용)
		}

		// ---- 여주인공 ----
		// 서하 호감도 : 만족 +5, 보통 +2, 불만 -3
		int delta = reaction == Reaction.GOOD ? 5 : reaction == Reaction.NORMAL ? 2 : -3;
		double rep = d.reputation();   // 지금 평판
		int bonus = rep >= 4.5 ? 2 : rep >= 4.0 ? 1 : rep < 3.0 ? -1 : 0;   // 평판이 좋은 가게일수록 호감
		d.addAffection( delta + bonus );   // 호감도 더하기
		// 평판 보너스 안내 글
		String bonusText = bonus > 0 ? "  (평판 보너스 +" + bonus + ")" : bonus < 0 ? "  (평판 -1)" : "";
		showPopup( "♥ 호감도 " + ( delta + bonus >= 0 ? "+" : "" ) + ( delta + bonus ) + bonusText   // 호감도 알림
		           + "    +" + UI.won( pay ), UI.PINK );   // 돈도 같이 표시

		// 그녀에게 준 술을 기억해 둔다 (나중에 "그날 그 술" 을 찾는다)
		if ( d.heroineVisit == 0 ) d.heroineFirst = madeRecipe;   // 첫 방문이면 처음 준 칵테일로 기억
		if ( madeRecipe != null ) d.heroineLast = madeRecipe;   // 아는 칵테일이면 마지막 준 칵테일로 기억

		String[] lines = reaction == Reaction.GOOD ? visit.drinkGood   // 반응에 맞는 서하 대사
		               : reaction == Reaction.NORMAL ? visit.drinkNormal : visit.drinkBad;   // 보통 / 불만 대사
		d.heroineVisit++;   // 방문 횟수 +1
		// 마지막 방문인데 호감도가 모자라면 작별
		// 마지막 방문이 끝났는데 호감도가 모자라면
		if ( d.heroineVisit >= HeroineStory.VISIT_COUNT && d.affection < GameData.MAX_AFFECTION ) {
			ArrayList<String> all = new ArrayList<>( Arrays.asList( lines ) );   // 반응 대사를 목록으로 바꾸고
			all.addAll( Arrays.asList( HeroineStory.FAREWELL ) );   // 작별 대사를 뒤에 붙임
			lines = all.toArray( new String[ 0 ] );   // 다시 배열로
			d.heroineGone = true;   // 더 이상 오지 않음
		}
		startTalk( lines, State.LEAVE );   // 대사 -> 끝나면 나감
	}

	private void showPopup( String text, Color c )   // 알림을 띄우는 메소드
	{
		popup = text;   // 글 저장
		popupColor = c;   // 색 저장
		popupFrames = 150;   // 150프레임(2.5초) 동안 보임
	}

	// ==================================================================
	//  매 프레임
	// ==================================================================
	@Override
	public void update()   // 매 프레임
	{
		if ( askingEnd ) return;              // "영업을 마칠까요?" 를 묻는 동안은 잠깐 멈춘다
		frames++;   // 상태 시간 증가
		dlg.update();   // 대사 글자 진행
		if ( popupFrames > 0 ) popupFrames--;   // 알림 시간 줄이기

		switch ( state ) {   // 상태에 따라 자동으로 진행
			case INTRO:   if ( frames > 170 ) nextCustomer(); break;   // 시작 안내가 약 3초 지나면 첫 손님
			case WALK_IN: if ( cur.walkIn() ) seated(); break;   // 손님이 자리에 도착하면 앉음 처리
			case SERVED:  if ( frames == 100 ) applyResult(); break;     // 1.6초 동안 마시는 연출
			case REACT:   if ( frames > 170 ) setState( State.LEAVE ); break;   // 반응을 약 3초 보여 준 뒤 나감
			case LEAVE:   if ( cur.walkOut() ) nextCustomer(); break;   // 손님이 화면 밖으로 나가면 다음 손님
			case DAY_END: if ( frames == 120 ) game.endDay(); break;   // 2초 뒤 하루 마감 (공과금, 엔딩 확인)
			default: break;   // 나머지 상태는 클릭을 기다림
		}
	}

	@Override
	public void onClick( Point p )   // 클릭 처리
	{
		// 영업 종료 확인 창
		if ( askingEnd ) {   // 영업 종료를 묻는 중이면
			int i = endChoice.hit( p );   // 몇 번 보기를 눌렀는지
			if ( i == 0 ) endBusiness();   // "영업 종료" 면 마감
			if ( i >= 0 ) askingEnd = false;   // 아무 보기나 눌렀으면 창 닫기
			return;   // 끝
		}
		if ( canEnd() && endButton.contains( p ) ) {   // 영업 종료 버튼을 눌렀으면
			// 남은 손님 수 (줄 + 아직 서빙 전인 지금 손님)
			int left = queue.size() + ( cur != null && ( state == State.WALK_IN || state == State.ORDER ) ? 1 : 0 );
			endChoice.set( "오늘 영업을 여기서 마칠까요?", new String[] { "영업 종료", "계속 영업" },   // 질문과 보기
			               new String[] { "남은 손님 : " + left , "다시 손님을 받아요" } );   // 보기별 설명
			askingEnd = true;   // 묻는 중으로
			return;   // 끝
		}
		switch ( state ) {   // 상태에 따라 나눔
			case INTRO:  if ( frames > 30 ) nextCustomer(); break;   // 시작 안내를 클릭하면 (0.5초 뒤부터) 바로 첫 손님
			case TALK:   nextLine(); break;   // 대화 중이면 다음 대사
			case CHOICE:   // 선택지면
				int i = choice.hit( p );   // 몇 번 보기인지
				if ( i >= 0 ) chooseAnswer( i );   // 보기를 눌렀으면 대답 처리
				break;   // switch 빠져나가기
			case ORDER:   // 주문 상태면
				if ( makeButton.contains( p ) ) game.openMake( cur );   // "만들러 가기" 를 누르면 제조 화면으로
				else dlg.finish();   // 다른 곳을 누르면 주문 대사를 바로 다 보여 줌
				break;   // switch 빠져나가기
			case REACT:  if ( frames > 40 ) setState( State.LEAVE ); break;   // 반응 중 클릭하면 바로 나감
			default: break;   // 나머지는 무시
		}
	}

	// ==================================================================
	//  그리기
	// ==================================================================
	@Override
	protected void draw( Graphics2D g )   // 화면 그리기
	{
		GameData d = game.data();   // 게임 데이터
		// [이미지] texture/background/bar.png  (사용자가 준 가게 안 그림, 1200x600 을 1280x720 에 맞게 키움)
		g.drawImage( UI.image( "background/bar.png" ), 0, 0, W, H, null );   // 바 배경 그림
		// 가운데 걸린 간판에 가게 이름 달기 (배경을 바꾸면 SIGN 위치도 간판 자리에 맞춰 주세요)
		UI.engrave( g, d.shopName, SIGN );   // 간판에 가게 이름 새기기

		// 손님 (카운터보다 먼저 그려서 하반신이 카운터에 가려지게)
		if ( cur != null ) cur.paint( g );   // 손님이 있으면 손님 그리기 (카운터보다 먼저 -> 하반신이 가려짐)

		// [이미지] texture/background/counter.png  (bar.png 의 아래 나무 카운터만 남긴 그림, 위쪽은 투명)
		//  [최적화] 그림의 투명한 윗부분은 건너뛰고, 실제로 색이 있는 아랫부분만 그린다 (보이는 모습은 같다)
		BufferedImage counter = UI.image( "background/counter.png" );   // 카운터 그림
		if ( counterTop < 0 ) counterTop = firstOpaqueRow( counter );   // 처음 한 번만 카운터 그림이 시작되는 줄을 찾음
		int dy = counterTop * H / counter.getHeight();   // 그 줄의 화면 y 위치
		// 카운터의 보이는 부분만 손님 위에 덮어 그림
		g.drawImage( counter, 0, dy, W, H, 0, counterTop, counter.getWidth(), counter.getHeight(), null );

		// 카운터 왼쪽 위의 장식용 빈 잔
		// [이미지] texture/glass/rocks.png
		g.drawImage( UI.image( Glass.ROCKS.emptyImage() ), 90, 440, 200, 200, null );   // 카운터 위 장식 잔

		drawDrink( g );   // 서빙한 술

		// 반응 말풍선 (만족/보통/불만)
		// 반응이 있고 손님이 있고 서빙/나감 상태가 아니면
		if ( reaction != null && cur != null && state != State.SERVED && state != State.LEAVE ) {
			BufferedImage bubble = UI.image( reaction.image );   // 반응 말풍선 그림
			g.drawImage( bubble, (int) cur.x + 50, cur.topY() - 60, null );   // 손님 머리 오른쪽 위에
		}

		drawHud( g );   // 위쪽 정보 막대

		// 대화 / 선택지 / 주문 / 반응 상태면
		if ( state == State.TALK || state == State.CHOICE || state == State.ORDER || state == State.REACT )
			dlg.draw( g );   // 대화창 그리기
		if ( state == State.ORDER ) {   // 주문 상태면
			UI.button( g, makeButton, "만들러 가기 ▶", mouse, true );   // 만들러 가기 버튼
			String limit = cur.order.timeLimit <= 0 ? "시간 제한 없음 ♥"   // 시간 제한이 없으면 서하 안내
			             // 보너스가 있으면 수상한 손님 안내
			             : cur.order.bonus > 1 ? String.format( "제한 %d초 · 성공하면 ×%.2f", (int) cur.order.timeLimit, cur.order.bonus )
			             : "제조 제한 시간 " + (int) cur.order.timeLimit + "초";   // 나머지는 제한 시간 안내
			UI.center( g, limit, makeButton.x + makeButton.width / 2, makeButton.y - 12, 18,   // 버튼 위에 안내 글
			           cur.order.bonus > 1 ? UI.PINK : UI.CREAM );   // 수상한 손님은 분홍색
		}
		if ( state == State.CHOICE )   // 선택지 상태면
			choice.draw( g, mouse );   // 선택지 창

		if ( state == State.INTRO ) drawIntro( g );   // 시작 안내 띠
		if ( state == State.DAY_END ) drawBanner( g, "오늘 영업 끝!", "정산!" );   // 하루 끝 띠

		// 떠오르는 글씨
		if ( popupFrames > 0 ) {   // 알림이 남아 있으면
			int y = 170 - ( 150 - popupFrames ) / 4;   // 시간이 지날수록 위로 떠오름
			UI.center( g, popup, W / 2, y, 30, popupColor );   // 알림 글
		}

		// 영업 종료 버튼 + 확인 창
		if ( canEnd() && !askingEnd )   // 영업 종료를 할 수 있고 묻는 중이 아니면
			UI.button( g, endButton, "영업 종료", mouse, true );   // 영업 종료 버튼
		if ( askingEnd )   // 묻는 중이면
			endChoice.draw( g, mouse );   // 묻는 창
	}

	// ------------------------------------------------------------------
	//  영업 종료
	// ------------------------------------------------------------------
	// 대화/선택지/서빙 중에는 누를 수 없다 (이야기나 돈 계산이 꼬이지 않게)
	private boolean canEnd()   // 지금 영업 종료를 할 수 있는지
	{
		return state == State.INTRO || state == State.WALK_IN || state == State.ORDER   // 대화나 선택지, 서빙 중이 아닐 때만
		    || state == State.REACT || state == State.LEAVE;   // (이어서)
	}

	// 남은 손님은 줄에서 빼고, 지금 손님이 주문 전이면 그냥 돌아가게 한다 -> 줄이 비면 DAY_END
	private void endBusiness()   // 영업을 여기서 마치는 메소드
	{
		queue.clear();   // 남은 손님 줄을 비움
		if ( state == State.INTRO ) {   // 시작 안내 중이면
			setState( State.DAY_END );   // 바로 하루 끝
		} else if ( state == State.WALK_IN || state == State.ORDER ) {   // 손님이 오는 중이거나 주문 중이면
			reaction = null;   // 반응 말풍선 없음
			showPopup( "여기까지! 손님이 돌아갑니다.", UI.CREAM );   // 알림
			setState( State.LEAVE );   // 손님을 내보냄 (나가면 줄이 비어서 하루 끝)
		}
		// REACT / LEAVE 중이면 지금 손님이 나간 뒤 줄이 비어 있으므로 자연스럽게 영업 종료
	}

	// 그림에서 처음으로 투명하지 않은 픽셀이 나오는 줄 (위에서부터 찾는다)
	private int counterTop = -1;   // 카운터 그림에서 처음 보이는 줄 (-1 = 아직 안 찾음)

	private static int firstOpaqueRow( BufferedImage img )   // 그림에서 투명하지 않은 첫 줄을 찾는 메소드
	{
		for ( int y = 0; y < img.getHeight(); y++ )   // 위에서부터 한 줄씩
			for ( int x = 0; x < img.getWidth(); x += 4 )   // 4픽셀 간격으로
				if ( ( img.getRGB( x, y ) >>> 24 ) != 0 )   // 투명도 값(맨 앞 8비트)이 0 이 아니면
					return y;   // 그 줄 번호
		return 0;   // 못 찾으면 0
	}

	// 서빙된 술 (카운터 위, 손님 앞). 마시는 동안 점점 투명해진다
	private void drawDrink( Graphics2D g )   // 서빙한 술을 그리는 메소드
	{
		if ( state != State.SERVED || drinkImage == null ) return;   // 서빙 상태가 아니거나 그림이 없으면 안 그림
		// 50프레임 뒤부터 서서히 사라짐 (마시는 연출)
		float alpha = frames < 50 ? 1f : Math.max( 0f, 1f - ( frames - 50 ) / 50f );
		Composite old = g.getComposite();   // 원래 투명도 기억
		g.setComposite( AlphaComposite.getInstance( AlphaComposite.SRC_OVER, alpha ) );   // 투명도 적용
		// [이미지] texture/drink/<칵테일>/<칵테일>_<잔>.png  (사용자가 준 그림, 100x100 -> 2배)
		g.drawImage( drinkImage, W / 2 - 100, 440, 200, 200, null );   // 카운터 가운데에 술
		g.setComposite( old );   // 투명도 원래대로
		UI.center( g, drinkName, W / 2, 210, 26, UI.CREAM );   // 술 이름
	}

	// 위쪽 정보 막대 : 일차, 돈, 평판, 손님 수, 호감도
	private void drawHud( Graphics2D g )   // 위쪽 정보 막대를 그리는 메소드
	{
		GameData d = game.data();   // 게임 데이터
		g.setColor( new Color( 12, 8, 12, 210 ) );   // 어두운 색
		g.fillRect( 0, 0, W, 50 );   // 막대
		g.setColor( new Color( 120, 90, 60 ) );   // 갈색
		g.fillRect( 0, 50, W, 3 );   // 막대 아래 선

		UI.shadow( g, d.day + "일차", 24, 36, 26, UI.GOLD );   // 날짜
		UI.shadow( g, UI.won( d.money ), 140, 36, 24, d.money < 0 ? UI.RED : Color.WHITE );   // 돈 (마이너스면 빨간색)
		// 평판
		UI.shadow( g, "평판 " + UI.stars( d.reputation() ) + String.format( " %.1f", d.reputation() ), 800, 36, 22, UI.GOLD );
		// 손님 진행 (몇 번째 / 전체)
		UI.shadow( g, "손님 " + Math.min( served + ( cur != null ? 1 : 0 ), total ) + "/" + total, 1030, 36, 22, UI.CREAM );
		if ( d.heroineVisit > 0 || ( cur != null && cur.isHeroine() ) ) {   // 서하를 만난 적이 있거나 지금 서하면
			// [이미지] texture/ui/heart.png  <- 하트 아이콘 사진 필요 (현재 임시)
			g.drawImage( UI.image( "ui/heart.png" ), 1150, 10, null );   // 하트 그림
			UI.shadow( g, "" + d.affection, 1196, 36, 22, UI.PINK );   // 호감도 숫자
		}
	}

	private void drawIntro( Graphics2D g )   // 시작 안내를 그리는 메소드
	{
		GameData d = game.data();   // 게임 데이터
		String sub = "오늘 손님 " + total + "명";   // 오늘 손님 수
		if ( !newMenu.isEmpty() ) sub += "   ·   새 메뉴 : " + newMenu;   // 새 메뉴가 있으면 덧붙임
		drawBanner( g, d.day + "일차 영업 시작", sub );   // 띠 그리기
		if ( heroineToday )   // 서하가 오는 날이면
			UI.center( g, "오늘은 왠지… 특별한 손님이 올 것 같다.", W / 2, 470, 24, UI.PINK );   // 힌트 글
	}

	private void drawBanner( Graphics2D g, String title, String sub )   // 가운데 띠를 그리는 메소드
	{
		g.setColor( new Color( 10, 6, 10, 200 ) );   // 반투명 어두운 색
		g.fillRect( 0, 250, W, 170 );   // 띠
		g.setColor( UI.GOLD );   // 금색
		g.fillRect( 0, 250, W, 3 );   // 위 선
		g.fillRect( 0, 417, W, 3 );   // 아래 선
		UI.center( g, title, W / 2, 335, 56, UI.GOLD );   // 제목
		g.setFont( UI.font( 24 ) );   // 부제목 글꼴
		int size = 24;   // 부제목 크기
		// 부제목이 화면보다 길면 크기를 줄임
		while ( size > 14 && g.getFontMetrics().stringWidth( sub ) > W - 80 ) g.setFont( UI.font( --size ) );
		UI.center( g, sub, W / 2, 390, size, UI.CREAM );   // 부제목
	}
}
