package cocktailbar;

import java.awt.*;
import java.awt.event.KeyEvent;
import javax.swing.*;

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
public class Game extends JPanel
{
	// 화면 이름 (카드 이름)
	public static final String TITLE = "title", PROLOGUE = "prologue", NAME = "name",
	                           BAR = "bar", MAKE = "make", SHOP = "shop", ENDING = "ending";

	// 화면 패널들
	public final TitlePanel title;
	public final ProloguePanel prologue;
	public final NamePanel name;
	public final BarPanel bar;
	public final MakePanel make;
	public final ShopPanel shop;
	public final EndingPanel ending;
	public final TransitionPane transition = new TransitionPane();
	public final CheatMenu cheat = new CheatMenu( this );       // ` 키 테스트 메뉴

	private final CardLayout cards = new CardLayout();
	private String current = TITLE;
	private GameData data = new GameData();

	public Game( String imagePath, int width, int height )
	{
		UI.imagePath = imagePath;                                  // 그림 폴더
		setLayout( cards );
		setPreferredSize( new Dimension( width, height ) );
		title    = new TitlePanel( this );
		prologue = new ProloguePanel( this );
		name     = new NamePanel( this );
		bar      = new BarPanel( this );
		make   = new MakePanel( this );
		shop   = new ShopPanel( this );
		ending = new EndingPanel( this );

		// 화면 7개를 카드처럼 쌓는다 (이름으로 꺼내 쓴다)
		add( title,    TITLE );       // 시작 화면
		add( prologue, PROLOGUE );    // 프롤로그 (만화 4칸)
		add( name,     NAME );        // 주인공 이름 / 가게 이름 입력
		add( bar,      BAR );         // 주문 받는 화면 (손님이 오는 바)
		add( make,     MAKE );        // 칵테일 만드는 화면
		add( shop,     SHOP );        // 하루 결산 + 재고/업그레이드 구매
		add( ending,   ENDING );      // 엔딩 화면

		// 각 화면의 타이머는 처음엔 모두 꺼 둔다 (보이는 화면만 show() 에서 켠다)
		for ( ViewPanel p : new ViewPanel[] { title, prologue, name, bar, make, shop, ending } )
			p.timer.stop();

		// 키보드 : 어느 화면이든 키를 누르면 지금 화면에 전달. ESC 는 게임 종료
		KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher( e -> {
			if ( e.getID() == KeyEvent.KEY_PRESSED ) {
				if ( e.getKeyCode() == KeyEvent.VK_ESCAPE ) askQuit();
				// ` 키 : 게임 진행 중(바 / 제조 / 결산)에만 테스트 메뉴 열고 닫기
				else if ( e.getKeyCode() == KeyEvent.VK_BACK_QUOTE ) {
					if ( !transition.isRunning() && ( current.equals( BAR ) || current.equals( MAKE ) || current.equals( SHOP ) ) )
						cheat.toggle();
				}
				else if ( !transition.isRunning() ) panel( current ).onKey( e );
			}
			return false;
		} );
	}

	// 게임 시작 : 시작 화면부터
	public void start()
	{
		show( TITLE );
	}

	public GameData data()      { return data; }
	public boolean isOnMake()   { return current.equals( MAKE ); }

	// ------------------------------------------------------------------
	//  화면 전환
	// ------------------------------------------------------------------
	private ViewPanel panel( String name )
	{
		switch ( name ) {
			case PROLOGUE: return prologue;
			case NAME:   return this.name;
			case BAR:    return bar;
			case MAKE:   return make;
			case SHOP:   return shop;
			case ENDING: return ending;
			default:     return title;
		}
	}

	private void show( String name )
	{
		panel( current ).timer.stop();        // 이전 화면의 타이머는 끄고
		current = name;
		cards.show( this, name );
		panel( name ).onShow();
		panel( name ).timer.start();          // 새 화면의 타이머를 켠다
	}

	// 커튼 효과와 함께 화면 바꾸기
	private void wipeTo( String label, String name )
	{
		transition.start( label, () -> show( name ) );
	}

	private void askQuit()
	{
		int answer = JOptionPane.showConfirmDialog( SwingUtilities.getWindowAncestor( this ),
		        "게임 종료\n(진행 상황은 하루 영업이 끝날 때 자동 저장)", "종료", JOptionPane.YES_NO_OPTION );
		if ( answer == JOptionPane.YES_OPTION )
			System.exit( 0 );
	}

	// ------------------------------------------------------------------
	//  게임 흐름
	// ------------------------------------------------------------------
	// 새 게임 : 프롤로그부터
	public void newGame()
	{
		GameData.deleteSave();
		data = new GameData();
		wipeTo( "", PROLOGUE );
	}

	// 프롤로그가 끝나거나 SKIP -> 이름 입력
	public void openNameInput()
	{
		wipeTo( "", NAME );
	}

	// 이름 입력 끝 -> 1일차 시작
	public void finishNames( String hero, String shop )
	{
		data.playerName = hero;
		data.shopName = shop;
		DialogueBox.heroName = hero;
		data.save();
		startDay();
	}

	public void continueGame()
	{
		GameData loaded = GameData.load();
		data = loaded != null ? loaded : new GameData();
		DialogueBox.heroName = data.playerName;
		startDay();
	}

	// 하루 영업 시작 -> 바 화면
	public void startDay()
	{
		bar.beginDay();
		wipeTo( data.day + "일차", BAR );
	}

	// 주문을 받고 "만들러 가기" -> 제조 화면
	public void openMake( Customer c )
	{
		make.begin( c );
		wipeTo( "MIX!", MAKE );
	}

	// 다 만들어서 "서빙하기" -> 바 화면으로 돌아가 손님에게 준다
	public void serve( Mix mix, Glass glass )
	{
		bar.receiveDrink( mix, glass );
		wipeTo( "SERVE!", BAR );
	}

	// 만드는 도중에 시간 초과 -> 바 화면으로 강제로 돌아간다
	public void timeoutInMake()
	{
		wipeTo( "TIME OVER", BAR );
	}

	// 하루 영업 끝 -> 공과금 -> 엔딩 확인 -> 결산 화면
	public void endDay()
	{
		data.payBills();                                             // 수도세 / 전기세 / 부가세
		if ( data.affection >= GameData.MAX_AFFECTION ) {          // 엔딩 B (결혼) 가 가장 우선
			ending.setEnding( EndingPanel.MARRY );
			wipeTo( "", ENDING );
			return;
		}
		if ( data.isBankrupt() ) {                                   // 엔딩 C (파산) : 돈이 마이너스
			ending.setEnding( EndingPanel.BANKRUPT );
			wipeTo( "", ENDING );
			return;
		}
		if ( data.money >= GameData.GOAL ) {                         // 엔딩 A (부자)
			ending.setEnding( EndingPanel.RICH );
			wipeTo( "", ENDING );
			return;
		}
		data.day++;               // 다음 날로 넘기고
		data.save();              // 자동 저장 (17장 파일 출력)
		shop.enter();
		wipeTo( "영업 종료", SHOP );
	}

	// 테스트 메뉴에서 엔딩 미리 보기 (끝나도 저장 기록은 지우지 않는다)
	public void previewEnding( char type )
	{
		ending.setEnding( type );
		ending.preview = true;
		wipeTo( "", ENDING );
	}

	public void backToTitle()
	{
		wipeTo( "", TITLE );
	}
}
