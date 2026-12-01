package cocktailbar;   // 이 파일이 cocktailbar 패키지에 속한다는 선언

import java.awt.*;   // CardLayout, Dimension, KeyboardFocusManager 같은 AWT 클래스
import java.awt.event.KeyEvent;   // 키 이벤트
import javax.swing.*;   // JPanel, JOptionPane 같은 Swing 클래스

// ===================================================================
//  게임 흐름 관리자 (그 자체가 화면 7개를 카드처럼 담은 패널)
// ===================================================================
//  - 화면 7개를 만들어 CardLayout 으로 쌓아 두고, 이름으로 꺼내 보여 준다 (화면 전환)
//  - 화면마다 수업 원본 ViewPanel 의 타이머(16ms)가 update + repaint 를 반복한다.
//    지금 보이는 화면의 타이머만 켜 두고, 화면을 바꿀 때 껐다 켠다 (가볍게)
//  - 새 게임 : 시작 화면 -> 프롤로그(만화 4칸) -> 이름 입력 -> 1일차
//  - 하루의 흐름 : 주문(바) <-> 제조 -> ... -> 공과금 -> 엔딩 확인 -> 결산(상점) -> 다음 날
//
//  예제의 QuestionPanel 이 cards.show( frame, 이름 ) 으로 화면을 바꾸던 것과 같은 방식이다.
//  메인은 이 패널 하나만 프레임에 끼우면 된다. (수업 원본 BulletDodgeGameMain 의 frame.getContentPane().add( panel ) 그대로)
public class Game extends JPanel   // 게임 관리자. 화면 7개를 카드처럼 겹쳐 두고 하나만 보여 줌
{
	// 화면 이름 (카드 이름)
	public static final String TITLE = "title", PROLOGUE = "prologue", NAME = "name",   // 화면 이름 상수 (카드 이름)
	                           BAR = "bar", MAKE = "make", SHOP = "shop", ENDING = "ending";   // 화면 이름 상수 (이어서)

	// 화면 패널들
	public final TitlePanel title;   // 시작 화면
	public final ProloguePanel prologue;   // 프롤로그 화면
	public final NamePanel name;   // 이름 입력 화면
	public final BarPanel bar;   // 바(주문) 화면
	public final MakePanel make;   // 칵테일 제조 화면
	public final ShopPanel shop;   // 결산/상점 화면
	public final EndingPanel ending;   // 엔딩 화면
	public final TransitionPane transition = new TransitionPane();   // 화면 전환 커튼 (Main 에서 GlassPane 으로 붙임)
	public final CheatMenu cheat = new CheatMenu( this );       // ` 키 테스트 메뉴

	private final CardLayout cards = new CardLayout();   // 카드처럼 한 장만 보여 주는 배치
	private String current = TITLE;   // 지금 보이는 화면 이름
	private GameData data = new GameData();   // 게임 데이터 (돈, 날짜, 재고, 호감도 …)

	public Game( String imagePath, int width, int height )   // 생성자 : 그림 폴더와 화면 크기를 받음
	{
		UI.imagePath = imagePath;                                  // 그림 폴더
		setLayout( cards );   // 카드 배치 사용
		setPreferredSize( new Dimension( width, height ) );   // 원하는 크기
		title    = new TitlePanel( this );   // 화면 7개를 만듦 (각 화면에 this = 게임을 넘겨줌)
		prologue = new ProloguePanel( this );   // 프롤로그
		name     = new NamePanel( this );   // 이름 입력
		bar      = new BarPanel( this );   // 바
		make   = new MakePanel( this );   // 제조
		shop   = new ShopPanel( this );   // 결산/상점
		ending = new EndingPanel( this );   // 엔딩

		// 화면 7개를 카드처럼 쌓는다 (이름으로 꺼내 쓴다)
		add( title,    TITLE );       // 시작 화면
		add( prologue, PROLOGUE );    // 프롤로그 (만화 4칸)
		add( name,     NAME );        // 주인공 이름 / 가게 이름 입력
		add( bar,      BAR );         // 주문 받는 화면 (손님이 오는 바)
		add( make,     MAKE );        // 칵테일 만드는 화면
		add( shop,     SHOP );        // 하루 결산 + 재고/업그레이드 구매
		add( ending,   ENDING );      // 엔딩 화면

		// 각 화면의 타이머는 처음엔 모두 꺼 둔다 (보이는 화면만 show() 에서 켠다)
		for ( ViewPanel p : new ViewPanel[] { title, prologue, name, bar, make, shop, ending } )   // 7개 화면을 하나씩
			p.timer.stop();   // 처음엔 타이머를 모두 끔 (보이는 화면만 켤 것)

		// 키보드 : 어느 화면이든 키를 누르면 지금 화면에 전달. ESC 는 게임 종료
		// 키를 누르면 어떤 화면에 있든 여기를 먼저 지나감 (람다식)
		KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher( e -> {
			if ( e.getID() == KeyEvent.KEY_PRESSED ) {   // 키를 누른 순간이면
				if ( e.getKeyCode() == KeyEvent.VK_ESCAPE ) askQuit();   // ESC 는 종료 확인창
				// ` 키 : 게임 진행 중(바 / 제조 / 결산)에만 테스트 메뉴 열고 닫기
				else if ( e.getKeyCode() == KeyEvent.VK_BACK_QUOTE ) {   // ` 키면
					// 전환 중이 아니고 바/제조/결산 화면일 때만
					if ( !transition.isRunning() && ( current.equals( BAR ) || current.equals( MAKE ) || current.equals( SHOP ) ) )
						cheat.toggle();   // 테스트 메뉴 열기/닫기
				}
				else if ( !transition.isRunning() ) panel( current ).onKey( e );   // 나머지 키는 지금 화면의 onKey 로 넘김
			}
			return false;   // false = 키 이벤트를 원래대로 계속 전달함
		} );
	}

	// 게임 시작 : 시작 화면부터
	public void start()   // 게임 시작 (Main 이 부름)
	{
		show( TITLE );   // 시작 화면을 보여 줌
	}

	public GameData data()      { return data; }   // 게임 데이터 꺼내기
	public boolean isOnMake()   { return current.equals( MAKE ); }   // 지금 제조 화면인지 (BarPanel 이 시간 처리할 때 씀)

	// ------------------------------------------------------------------
	//  화면 전환
	// ------------------------------------------------------------------
	private ViewPanel panel( String name )   // 화면 이름 -> 화면 객체
	{
		switch ( name ) {   // 이름에 따라 나눔
			case PROLOGUE: return prologue;   // 프롤로그
			case NAME:   return this.name;   // 이름 입력 (매개변수 name 과 구분하려고 this.name)
			case BAR:    return bar;   // 바
			case MAKE:   return make;   // 제조
			case SHOP:   return shop;   // 결산/상점
			case ENDING: return ending;   // 엔딩
			default:     return title;   // 나머지는 시작 화면
		}
	}

	private void show( String name )   // 화면을 바로 바꾸는 메소드 (커튼이 다 닫힌 순간 불림)
	{
		panel( current ).timer.stop();        // 이전 화면의 타이머는 끄고
		current = name;   // 지금 화면 이름 바꾸기
		cards.show( this, name );   // 카드 배치에서 그 화면을 보이게 함
		panel( name ).onShow();   // 그 화면의 준비 작업
		panel( name ).timer.start();          // 새 화면의 타이머를 켠다
	}

	// 커튼 효과와 함께 화면 바꾸기
	private void wipeTo( String label, String name )   // 커튼을 닫았다가 화면을 바꾸고 다시 여는 메소드
	{
		transition.start( label, () -> show( name ) );   // 커튼이 다 닫히면 show(name) 을 실행하라고 넘김 (람다식)
	}

	private void askQuit()   // 종료 확인창
	{
		int answer = JOptionPane.showConfirmDialog( SwingUtilities.getWindowAncestor( this ),   // 예/아니오 창을 띄움
		        // 창 안의 글과 제목
		        "게임 종료\n(진행 상황은 하루 영업이 끝날 때 자동 저장)", "종료", JOptionPane.YES_NO_OPTION );
		if ( answer == JOptionPane.YES_OPTION )   // "예" 를 눌렀으면
			System.exit( 0 );   // 프로그램 종료
	}

	// ------------------------------------------------------------------
	//  게임 흐름
	// ------------------------------------------------------------------
	// 새 게임 : 프롤로그부터
	public void newGame()   // 새 게임 (시작 화면에서 부름)
	{
		GameData.deleteSave();   // 저장 파일을 지움
		data = new GameData();   // 데이터를 처음 상태로
		wipeTo( "", PROLOGUE );   // 프롤로그로
	}

	// 프롤로그가 끝나거나 SKIP -> 이름 입력
	public void openNameInput()   // 프롤로그가 끝나면 (ProloguePanel 이 부름)
	{
		wipeTo( "", NAME );   // 이름 입력 화면으로
	}

	// 이름 입력 끝 -> 1일차 시작
	public void finishNames( String hero, String shop )   // 이름 입력이 끝나면 (NamePanel 이 부름)
	{
		data.playerName = hero;   // 주인공 이름 저장
		data.shopName = shop;   // 가게 이름 저장
		DialogueBox.heroName = hero;   // 대화창의 "나" 이름을 바꿈
		data.save();   // 바로 저장
		startDay();   // 1일차 시작
	}

	public void continueGame()   // 이어하기 (시작 화면에서 부름)
	{
		GameData loaded = GameData.load();   // 저장 파일 읽기 (없거나 망가졌으면 null)
		data = loaded != null ? loaded : new GameData();   // 읽었으면 그것, 아니면 새 데이터
		DialogueBox.heroName = data.playerName;   // 대화창의 "나" 이름을 바꿈
		startDay();   // 하루 시작
	}

	// 하루 영업 시작 -> 바 화면
	public void startDay()   // 하루 시작
	{
		bar.beginDay();   // 오늘 손님 목록을 준비함
		wipeTo( data.day + "일차", BAR );   // "N일차" 커튼과 함께 바 화면으로
	}

	// 주문을 받고 "만들러 가기" -> 제조 화면
	public void openMake( Customer c )   // 제조 화면 열기 (BarPanel 이 부름)
	{
		make.begin( c );   // 제조 화면에 손님을 넘겨 준비시킴
		wipeTo( "MIX!", MAKE );   // "MIX!" 커튼과 함께 제조 화면으로
	}

	// 다 만들어서 "서빙하기" -> 바 화면으로 돌아가 손님에게 준다
	public void serve( Mix mix, Glass glass )   // 서빙 (MakePanel 이 부름)
	{
		bar.receiveDrink( mix, glass );   // 바 화면에 만든 술과 잔을 넘김 (채점, 반응)
		wipeTo( "SERVE!", BAR );   // "SERVE!" 커튼과 함께 바 화면으로
	}

	// 만드는 도중에 시간 초과 -> 바 화면으로 강제로 돌아간다
	public void timeoutInMake()   // 제조 중 시간 초과 (BarPanel 이 부름)
	{
		wipeTo( "TIME OVER", BAR );   // "TIME OVER" 커튼과 함께 바 화면으로
	}

	// 하루 영업 끝 -> 공과금 -> 엔딩 확인 -> 결산 화면
	public void endDay()   // 하루 영업이 끝나면 (BarPanel 이 부름)
	{
		data.payBills();                                             // 수도세 / 전기세 / 부가세
		if ( data.affection >= GameData.MAX_AFFECTION ) {          // 엔딩 B (결혼) 가 가장 우선
			ending.setEnding( EndingPanel.MARRY );   // 결혼 엔딩으로 정하고
			wipeTo( "", ENDING );   // 엔딩 화면으로
			return;   // 결산 화면으로 가지 않음
		}
		if ( data.isBankrupt() ) {                                   // 엔딩 C (파산) : 돈이 마이너스
			ending.setEnding( EndingPanel.BANKRUPT );   // 파산 엔딩
			wipeTo( "", ENDING );   // 엔딩 화면으로
			return;   // 끝
		}
		if ( data.money >= GameData.GOAL ) {                         // 엔딩 A (부자)
			ending.setEnding( EndingPanel.RICH );   // 부자 엔딩
			wipeTo( "", ENDING );   // 엔딩 화면으로
			return;   // 끝
		}
		data.day++;               // 다음 날로 넘기고
		data.save();              // 자동 저장 (17장 파일 출력)
		shop.enter();   // 결산 화면 준비
		wipeTo( "영업 종료", SHOP );   // "영업 종료" 커튼과 함께 결산 화면으로
	}

	// 테스트 메뉴에서 엔딩 미리 보기 (끝나도 저장 기록은 지우지 않는다)
	public void previewEnding( char type )   // 테스트 메뉴에서 엔딩 바로 보기 (CheatMenu 가 부름)
	{
		ending.setEnding( type );   // 엔딩 종류 정하기
		ending.preview = true;   // 미리보기 표시 (엔딩이 끝나도 저장을 지우지 않게)
		wipeTo( "", ENDING );   // 엔딩 화면으로
	}

	public void backToTitle()   // 시작 화면으로 돌아가기 (EndingPanel 이 부름)
	{
		wipeTo( "", TITLE );   // 커튼과 함께 시작 화면으로
	}
}
