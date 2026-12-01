package cocktailbar;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Random;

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
public class BarPanel extends ViewPanel
{
	private enum State { INTRO, WALK_IN, TALK, CHOICE, ORDER, SERVED, REACT, LEAVE, DAY_END }

	// 배경 그림(bar.png) 안의 나무 간판 위치. 여기에 가게 이름을 새긴다 (참고 그림의 나무판)
	public static final Rectangle SIGN = new Rectangle( 490, 102, 306, 60 );   // 가운데 걸린 간판 자리

	private static final int MYSTERY_FROM_DAY = 4;      // 수상한(변칙) 손님은 4일차부터
	private static final int MYSTERY_PERCENT = 20;      // 손님 한 명이 수상한 손님일 확률

	private static final String[] GOOD_LINES = { "최고예요! 딱 원하던 맛이에요.", "와, 여기 단골 해야겠네요!", "완벽해요. 팁 두고 갈게요." };
	private static final String[] NORMAL_LINES = { "음… 나쁘진 않네요.", "조금 아쉽지만 마실 만해요.", "제가 원한 거랑 살짝 다른데…" };
	private static final String[] BAD_LINES = { "이게 뭐예요? 주문한 거랑 전혀 달라요!", "…이건 돈 못 내겠어요.", "다신 안 올래요." };

	private final ArrayList<Customer> queue = new ArrayList<>();   // 오늘 남은 손님들
	private Customer cur;                                           // 지금 손님
	private int served, total;
	private State state = State.INTRO, afterTalk;
	private int frames;                                             // 지금 상태가 된 뒤 지난 프레임

	private final DialogueBox dlg = new DialogueBox();
	private final ChoiceBox choice = new ChoiceBox();
	private String[] talk = {};
	private int talkIndex;
	private HeroineStory.Visit visit;

	// 서빙한 술 정보
	private BufferedImage drinkImage;
	private String drinkName = "";
	private Recipe madeRecipe;
	private Reaction reaction;
	private long pay;

	// 화면 위쪽에 잠깐 떠오르는 글씨 (+12,000원 같은 것)
	private String popup = "";
	private Color popupColor = Color.WHITE;
	private int popupFrames;

	private String newMenu = "";
	private boolean heroineToday;
	private final Random rand = new Random();
	private final Rectangle makeButton = new Rectangle( 1000, 380, 240, 58 );

	// [영업 종료] 버튼 : 남은 손님을 돌려보내고 바로 결산으로 간다
	private final Rectangle endButton = new Rectangle( 1110, 64, 150, 40 );
	private final ChoiceBox endChoice = new ChoiceBox();
	private boolean askingEnd;

	public BarPanel( Game game )
	{
		super( game );
	}

	// ==================================================================
	//  하루 시작 : 오늘 올 손님들을 줄 세운다
	// ==================================================================
	public void beginDay()
	{
		GameData d = game.data();
		d.resetToday();
		queue.clear();

		// 일반 손님 + 가끔 수상한(변칙) 손님
		for ( int i = 0; i < d.customersToday(); i++ ) {
			boolean mystery = d.day >= MYSTERY_FROM_DAY && rand.nextInt( 100 ) < MYSTERY_PERCENT;
			queue.add( new Customer( mystery ? Customer.Type.MYSTERY : Customer.Type.random( rand ) ) );
		}
		// 여주인공 : 오는 날이면 "마지막" 손님으로 온다. 그리고 다음 방문 날(3~4일 뒤)을 정해 둔다
		heroineToday = d.isHeroineDay();
		if ( heroineToday ) {
			queue.add( new Customer( Customer.Type.HEROINE ) );
			d.scheduleNextHeroine( rand );
		}
		total = queue.size();
		served = 0;

		newMenu = d.newMenuNote;        // 어제 해금한 술의 새 메뉴 안내
		d.newMenuNote = "";

		cur = null;
		drinkImage = null;
		reaction = null;
		setState( State.INTRO );
	}

	private void setState( State s )
	{
		state = s;
		frames = 0;
	}

	private void nextCustomer()
	{
		if ( cur != null ) served++;
		drinkImage = null;
		reaction = null;
		if ( queue.isEmpty() ) {
			cur = null;
			setState( State.DAY_END );
			return;
		}
		cur = queue.remove( 0 );
		setState( State.WALK_IN );
	}

	// 손님이 자리에 앉았을 때
	private void seated()
	{
		GameData d = game.data();
		if ( cur.isHeroine() ) {
			// 여주인공 : 대화 -> 선택지
			visit = HeroineStory.get( d.heroineVisit );
			choice.set( visit.question, visit.options, null );
			startTalk( visit.intro, State.CHOICE );
			return;
		}
		// 일반 손님은 바로 주문 (수상한 손님은 기분 주문)
		cur.order = cur.type == Customer.Type.MYSTERY ? Order.mystery( d, rand ) : Order.random( d, rand );
		dlg.say( cur.type.name, null, cur.order.text );
		setState( State.ORDER );
	}

	// ------------------------------------------------------------------
	//  대사 여러 줄 보여 주기. 다 끝나면 after 상태로
	// ------------------------------------------------------------------
	private void startTalk( String[] lines, State after )
	{
		talk = lines;
		talkIndex = 0;
		afterTalk = after;
		dlg.sayLine( lines[ 0 ] );
		setState( State.TALK );
	}

	private void nextLine()
	{
		if ( !dlg.isDone() ) {          // 글자가 아직 나오는 중이면 한 번에 다 보여 주기
			dlg.finish();
			return;
		}
		talkIndex++;
		if ( talkIndex < talk.length )
			dlg.sayLine( talk[ talkIndex ] );
		else
			setState( afterTalk );      // 마지막 대사는 화면에 그대로 남는다 (주문 대사 등)
	}

	// 여주인공 선택지를 골랐을 때
	private void chooseAnswer( int i )
	{
		GameData d = game.data();
		boolean ok = ( i == visit.correct );
		d.addAffection( ok ? 5 : -2 );
		showPopup( ok ? "♥ 호감도 +5" : "♥ 호감도 -2", ok ? UI.PINK : new Color( 170, 170, 190 ) );

		// 대답에 대한 반응 + 주문 대사
		String[] reply = ok ? visit.good : visit.bad;
		String[] lines = Arrays.copyOf( reply, reply.length + 1 );
		lines[ reply.length ] = visit.orderLine;

		String orderText = visit.orderLine.substring( visit.orderLine.indexOf( '|' ) + 1 );
		cur.order = new Order( orderText, visit.accepts( d ), 0 );   // 0 = 시간 제한 없음
		startTalk( lines, State.ORDER );
	}

	// ==================================================================
	//  제한 시간 : 술을 만드는 동안(제조 화면)만 흐른다. Game 이 매 프레임 불러 준다
	// ==================================================================
	public void tickPatience()
	{
		if ( state != State.ORDER || cur == null || cur.order == null || cur.order.timeLimit <= 0 )
			return;
		cur.timeLeft -= 1 / 60.0;
		if ( cur.timeLeft <= 0 )
			timeout();
	}

	private void timeout()
	{
		GameData d = game.data();
		reaction = Reaction.BAD;
		d.addRating( reaction );
		drinkImage = null;
		dlg.say( cur.type.name, null, "너무 늦잖아요! 그냥 갈게요." );
		showPopup( "시간 초과!  평판 하락", UI.RED );
		setState( State.REACT );
		game.make.abort();
		game.timeoutInMake();           // 제조 화면에서 바 화면으로 끌려 나온다
	}

	// ==================================================================
	//  서빙 : 제조 화면에서 다 만든 술을 받는다
	// ==================================================================
	public void receiveDrink( Mix mix, Glass glass )
	{
		madeRecipe = mix.findRecipe();
		if ( madeRecipe != null ) {
			drinkImage = UI.image( madeRecipe.drinkImage( glass ) );
			drinkName = madeRecipe.name;
		} else {
			// 레시피에 없는 조합 = 알 수 없는 술 -> 가장 비슷한 술 그림을 모자이크 처리
			drinkImage = UI.mosaic( mix.closest().drinkImage( glass ), 10 );
			drinkName = "알 수 없는 술";
		}
		reaction = cur.order.judge( mix, glass );
		pay = game.data().payment( cur.order.priceRecipe( mix ), reaction, cur.order.bonus );
		setState( State.SERVED );
	}

	// 손님이 다 마신 뒤 : 평판, 돈, (여주인공이면 호감도) 반영
	private void applyResult()
	{
		GameData d = game.data();
		d.addRating( reaction );
		d.money += pay;
		d.todayEarn += pay;

		if ( !cur.isHeroine() ) {
			String[] lines = reaction == Reaction.GOOD ? GOOD_LINES : reaction == Reaction.NORMAL ? NORMAL_LINES : BAD_LINES;
			dlg.say( cur.type.name, null, lines[ rand.nextInt( lines.length ) ] );
			String bonusText = reaction == Reaction.GOOD && cur.order.bonus > 1
			                   ? String.format( "  (변칙 손님 보너스 ×%.2f)", cur.order.bonus ) : "";
			showPopup( pay > 0 ? "+" + UI.won( pay ) + bonusText : "0원 …", pay > 0 ? UI.GOLD : UI.RED );
			setState( State.REACT );
			return;
		}

		// ---- 여주인공 ----
		int delta = reaction == Reaction.GOOD ? 5 : reaction == Reaction.NORMAL ? 2 : -3;
		double rep = d.reputation();
		int bonus = rep >= 4.5 ? 2 : rep >= 4.0 ? 1 : rep < 3.0 ? -1 : 0;   // 평판이 좋은 가게일수록 호감
		d.addAffection( delta + bonus );
		String bonusText = bonus > 0 ? "  (평판 보너스 +" + bonus + ")" : bonus < 0 ? "  (평판 -1)" : "";
		showPopup( "♥ 호감도 " + ( delta + bonus >= 0 ? "+" : "" ) + ( delta + bonus ) + bonusText
		           + "    +" + UI.won( pay ), UI.PINK );

		// 그녀에게 준 술을 기억해 둔다 (나중에 "그날 그 술" 을 찾는다)
		if ( d.heroineVisit == 0 ) d.heroineFirst = madeRecipe;
		if ( madeRecipe != null ) d.heroineLast = madeRecipe;

		String[] lines = reaction == Reaction.GOOD ? visit.drinkGood
		               : reaction == Reaction.NORMAL ? visit.drinkNormal : visit.drinkBad;
		d.heroineVisit++;
		// 마지막 방문인데 호감도가 모자라면 작별
		if ( d.heroineVisit >= HeroineStory.VISIT_COUNT && d.affection < GameData.MAX_AFFECTION ) {
			ArrayList<String> all = new ArrayList<>( Arrays.asList( lines ) );
			all.addAll( Arrays.asList( HeroineStory.FAREWELL ) );
			lines = all.toArray( new String[ 0 ] );
			d.heroineGone = true;
		}
		startTalk( lines, State.LEAVE );
	}

	private void showPopup( String text, Color c )
	{
		popup = text;
		popupColor = c;
		popupFrames = 150;
	}

	// ==================================================================
	//  매 프레임
	// ==================================================================
	@Override
	public void update()
	{
		if ( askingEnd ) return;              // "영업을 마칠까요?" 를 묻는 동안은 잠깐 멈춘다
		frames++;
		dlg.update();
		if ( popupFrames > 0 ) popupFrames--;

		switch ( state ) {
			case INTRO:   if ( frames > 170 ) nextCustomer(); break;
			case WALK_IN: if ( cur.walkIn() ) seated(); break;
			case SERVED:  if ( frames == 100 ) applyResult(); break;     // 1.6초 동안 마시는 연출
			case REACT:   if ( frames > 170 ) setState( State.LEAVE ); break;
			case LEAVE:   if ( cur.walkOut() ) nextCustomer(); break;
			case DAY_END: if ( frames == 120 ) game.endDay(); break;
			default: break;
		}
	}

	@Override
	public void onClick( Point p )
	{
		// 영업 종료 확인 창
		if ( askingEnd ) {
			int i = endChoice.hit( p );
			if ( i == 0 ) endBusiness();
			if ( i >= 0 ) askingEnd = false;
			return;
		}
		if ( canEnd() && endButton.contains( p ) ) {
			int left = queue.size() + ( cur != null && ( state == State.WALK_IN || state == State.ORDER ) ? 1 : 0 );
			endChoice.set( "오늘 영업을 여기서 마칠까요?", new String[] { "영업 종료", "계속 영업" },
			               new String[] { "남은 손님 : " + left , "다시 손님을 받아요" } );
			askingEnd = true;
			return;
		}
		switch ( state ) {
			case INTRO:  if ( frames > 30 ) nextCustomer(); break;
			case TALK:   nextLine(); break;
			case CHOICE:
				int i = choice.hit( p );
				if ( i >= 0 ) chooseAnswer( i );
				break;
			case ORDER:
				if ( makeButton.contains( p ) ) game.openMake( cur );
				else dlg.finish();
				break;
			case REACT:  if ( frames > 40 ) setState( State.LEAVE ); break;
			default: break;
		}
	}

	// ==================================================================
	//  그리기
	// ==================================================================
	@Override
	protected void draw( Graphics2D g )
	{
		GameData d = game.data();
		// [이미지] texture/background/bar.png  (사용자가 준 가게 안 그림, 1200x600 을 1280x720 에 맞게 키움)
		g.drawImage( UI.image( "background/bar.png" ), 0, 0, W, H, null );
		// 가운데 걸린 간판에 가게 이름 달기 (배경을 바꾸면 SIGN 위치도 간판 자리에 맞춰 주세요)
		UI.engrave( g, d.shopName, SIGN );

		// 손님 (카운터보다 먼저 그려서 하반신이 카운터에 가려지게)
		if ( cur != null ) cur.paint( g );

		// [이미지] texture/background/counter.png  (bar.png 의 아래 나무 카운터만 남긴 그림, 위쪽은 투명)
		//  [최적화] 그림의 투명한 윗부분은 건너뛰고, 실제로 색이 있는 아랫부분만 그린다 (보이는 모습은 같다)
		BufferedImage counter = UI.image( "background/counter.png" );
		if ( counterTop < 0 ) counterTop = firstOpaqueRow( counter );
		int dy = counterTop * H / counter.getHeight();
		g.drawImage( counter, 0, dy, W, H, 0, counterTop, counter.getWidth(), counter.getHeight(), null );

		// 카운터 왼쪽 위의 장식용 빈 잔
		// [이미지] texture/glass/rocks.png
		g.drawImage( UI.image( Glass.ROCKS.emptyImage() ), 90, 440, 200, 200, null );

		drawDrink( g );

		// 반응 말풍선 (만족/보통/불만)
		if ( reaction != null && cur != null && state != State.SERVED && state != State.LEAVE ) {
			BufferedImage bubble = UI.image( reaction.image );
			g.drawImage( bubble, (int) cur.x + 50, cur.topY() - 60, null );
		}

		drawHud( g );

		if ( state == State.TALK || state == State.CHOICE || state == State.ORDER || state == State.REACT )
			dlg.draw( g );
		if ( state == State.ORDER ) {
			UI.button( g, makeButton, "만들러 가기 ▶", mouse, true );
			String limit = cur.order.timeLimit <= 0 ? "시간 제한 없음 ♥"
			             : cur.order.bonus > 1 ? String.format( "제한 %d초 · 성공하면 ×%.2f", (int) cur.order.timeLimit, cur.order.bonus )
			             : "제조 제한 시간 " + (int) cur.order.timeLimit + "초";
			UI.center( g, limit, makeButton.x + makeButton.width / 2, makeButton.y - 12, 18,
			           cur.order.bonus > 1 ? UI.PINK : UI.CREAM );
		}
		if ( state == State.CHOICE )
			choice.draw( g, mouse );

		if ( state == State.INTRO ) drawIntro( g );
		if ( state == State.DAY_END ) drawBanner( g, "오늘 영업 끝!", "정산!" );

		// 떠오르는 글씨
		if ( popupFrames > 0 ) {
			int y = 170 - ( 150 - popupFrames ) / 4;
			UI.center( g, popup, W / 2, y, 30, popupColor );
		}

		// 영업 종료 버튼 + 확인 창
		if ( canEnd() && !askingEnd )
			UI.button( g, endButton, "영업 종료", mouse, true );
		if ( askingEnd )
			endChoice.draw( g, mouse );
	}

	// ------------------------------------------------------------------
	//  영업 종료
	// ------------------------------------------------------------------
	// 대화/선택지/서빙 중에는 누를 수 없다 (이야기나 돈 계산이 꼬이지 않게)
	private boolean canEnd()
	{
		return state == State.INTRO || state == State.WALK_IN || state == State.ORDER
		    || state == State.REACT || state == State.LEAVE;
	}

	// 남은 손님은 줄에서 빼고, 지금 손님이 주문 전이면 그냥 돌아가게 한다 -> 줄이 비면 DAY_END
	private void endBusiness()
	{
		queue.clear();
		if ( state == State.INTRO ) {
			setState( State.DAY_END );
		} else if ( state == State.WALK_IN || state == State.ORDER ) {
			reaction = null;
			showPopup( "여기까지! 손님이 돌아갑니다.", UI.CREAM );
			setState( State.LEAVE );
		}
		// REACT / LEAVE 중이면 지금 손님이 나간 뒤 줄이 비어 있으므로 자연스럽게 영업 종료
	}

	// 그림에서 처음으로 투명하지 않은 픽셀이 나오는 줄 (위에서부터 찾는다)
	private int counterTop = -1;

	private static int firstOpaqueRow( BufferedImage img )
	{
		for ( int y = 0; y < img.getHeight(); y++ )
			for ( int x = 0; x < img.getWidth(); x += 4 )
				if ( ( img.getRGB( x, y ) >>> 24 ) != 0 )
					return y;
		return 0;
	}

	// 서빙된 술 (카운터 위, 손님 앞). 마시는 동안 점점 투명해진다
	private void drawDrink( Graphics2D g )
	{
		if ( state != State.SERVED || drinkImage == null ) return;
		float alpha = frames < 50 ? 1f : Math.max( 0f, 1f - ( frames - 50 ) / 50f );
		Composite old = g.getComposite();
		g.setComposite( AlphaComposite.getInstance( AlphaComposite.SRC_OVER, alpha ) );
		// [이미지] texture/drink/<칵테일>/<칵테일>_<잔>.png  (사용자가 준 그림, 100x100 -> 2배)
		g.drawImage( drinkImage, W / 2 - 100, 440, 200, 200, null );
		g.setComposite( old );
		UI.center( g, drinkName, W / 2, 210, 26, UI.CREAM );
	}

	// 위쪽 정보 막대 : 일차, 돈, 평판, 손님 수, 호감도
	private void drawHud( Graphics2D g )
	{
		GameData d = game.data();
		g.setColor( new Color( 12, 8, 12, 210 ) );
		g.fillRect( 0, 0, W, 50 );
		g.setColor( new Color( 120, 90, 60 ) );
		g.fillRect( 0, 50, W, 3 );

		UI.shadow( g, d.day + "일차", 24, 36, 26, UI.GOLD );
		UI.shadow( g, UI.won( d.money ), 140, 36, 24, d.money < 0 ? UI.RED : Color.WHITE );
		UI.shadow( g, "평판 " + UI.stars( d.reputation() ) + String.format( " %.1f", d.reputation() ), 800, 36, 22, UI.GOLD );
		UI.shadow( g, "손님 " + Math.min( served + ( cur != null ? 1 : 0 ), total ) + "/" + total, 1030, 36, 22, UI.CREAM );
		if ( d.heroineVisit > 0 || ( cur != null && cur.isHeroine() ) ) {
			// [이미지] texture/ui/heart.png  <- 하트 아이콘 사진 필요 (현재 임시)
			g.drawImage( UI.image( "ui/heart.png" ), 1150, 10, null );
			UI.shadow( g, "" + d.affection, 1196, 36, 22, UI.PINK );
		}
	}

	private void drawIntro( Graphics2D g )
	{
		GameData d = game.data();
		String sub = "오늘 손님 " + total + "명";
		if ( !newMenu.isEmpty() ) sub += "   ·   새 메뉴 : " + newMenu;
		drawBanner( g, d.day + "일차 영업 시작", sub );
		if ( heroineToday )
			UI.center( g, "오늘은 왠지… 특별한 손님이 올 것 같다.", W / 2, 470, 24, UI.PINK );
	}

	private void drawBanner( Graphics2D g, String title, String sub )
	{
		g.setColor( new Color( 10, 6, 10, 200 ) );
		g.fillRect( 0, 250, W, 170 );
		g.setColor( UI.GOLD );
		g.fillRect( 0, 250, W, 3 );
		g.fillRect( 0, 417, W, 3 );
		UI.center( g, title, W / 2, 335, 56, UI.GOLD );
		g.setFont( UI.font( 24 ) );
		int size = 24;
		while ( size > 14 && g.getFontMetrics().stringWidth( sub ) > W - 80 ) g.setFont( UI.font( --size ) );
		UI.center( g, sub, W / 2, 390, size, UI.CREAM );
	}
}
