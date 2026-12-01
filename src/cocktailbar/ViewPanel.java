// JAVA 프로그래밍 - https://codereading101.github.io/JAVA/
// 소스파일 - https://github.com/CodeReading101/JAVA/blob/main/src/move/ViewPanel.java
//
// [수정 내역] 수업 원본 ViewPanel(타이머로 update + repaint 를 반복하는 패널)을 칵테일 바의 모든 화면이 상속받는 부모로 고쳐 썼다.
//  [수정] package / 화면 크기 / 타이머 간격(100ms -> 16ms) / character 가 없을 때(null) 처리
//  [추가] 아래쪽 "추가" 표시 부분 : 화면 꽉 채우기(1280x720 을 모니터 크기로 확대), 마우스 좌표 변환, 클릭/키 전달
//  자식 화면(TitlePanel, BarPanel ...)은 draw / update / onClick / onKey / onShow 만 채우면 된다.

package cocktailbar;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;

// 뷰 패널
public class ViewPanel extends JPanel
{
	protected ObjectByKey character;
	protected Timer timer;

	// [추가] 게임 화면은 항상 1280 x 720 이라고 생각하고 그린다 (가상 화면)
	public static final int W = 1280, H = 720;
	protected Game game;                                  // [추가] 화면 전환을 부탁할 게임 관리자
	protected Point mouse = new Point( -100, -100 );      // [추가] 마우스 위치 (1280x720 기준)

	public ViewPanel( ObjectByKey character ){
		// 키리스너에 방향키로 이동하는 캐릭터를 등록
		this.character = character;
		addKeyListener( character );
		setFocusable( true );
		requestFocus();
		setPreferredSize( new Dimension( W, H ) );

		// 주기적으로 활성화되는 타이머 등록
		timer = new Timer( 16, new ActionListener() {
		                	@Override
		                	public void actionPerformed( ActionEvent event ) {
		                		if ( !isShowing() ) return;                      // [추가] 보이는 화면만 움직인다
		                		if ( game != null ) game.transition.update();    // [추가] 화면 전환(커튼) 효과도 함께 진행
		                		if ( game != null && game.cheat.isOpen() ) { repaint(); return; }   // [추가] 테스트 메뉴가 열려 있으면 멈춤
		                		update();
		                		repaint();
		                	}
		                });
		timer.start();
	}

	// [추가] 칵테일 바 화면용 생성자 : 방향키 캐릭터 없이, 게임 관리자만 받는다
	public ViewPanel( Game game ) {
		this( (ObjectByKey) null );
		this.game = game;
		setBackground( Color.BLACK );
		MouseAdapter m = new MouseAdapter() {
			@Override public void mousePressed( MouseEvent e ) {
				mouse = toVirtual( e.getPoint() );
				if ( game.cheat.isOpen() ) { game.cheat.onClick( mouse ); return; }   // 테스트 메뉴가 먼저 받는다
				if ( !game.transition.isRunning() )      // 화면 전환 중에는 클릭 무시
					onClick( mouse );
			}
			@Override public void mouseMoved( MouseEvent e )   { mouse = toVirtual( e.getPoint() ); }
			@Override public void mouseDragged( MouseEvent e ) { mouse = toVirtual( e.getPoint() ); }
		};
		addMouseListener( m );
		addMouseMotionListener( m );
	}

	// 최신 정보 업데이트
	protected void update() {
		if ( character != null ) character.move();
	}

	// 화면 출력
	@Override
	public void paint( Graphics g ){
		super.paint( g );
		if ( character != null ) character.paint( g );
		Toolkit.getDefaultToolkit().sync();             // [추가] 일부 컴퓨터에서 화면이 끊겨 보이는 것을 줄인다
	}

	// ==================================================================
	//  [추가] 화면 꽉 채우기
	//  1280x720 으로 그린 것을 비율을 지키며 모니터 크기만큼 늘린다 (남는 곳은 검은 띠)
	// ==================================================================
	private double scale() {
		return Math.min( getWidth() / (double) W, getHeight() / (double) H );
	}

	// 실제 마우스 좌표 -> 1280x720 기준 좌표
	private Point toVirtual( Point p ) {
		double s = scale();
		double ox = ( getWidth() - W * s ) / 2, oy = ( getHeight() - H * s ) / 2;
		return new Point( (int) ( ( p.x - ox ) / s ), (int) ( ( p.y - oy ) / s ) );
	}

	// 1280x720 기준 네모 -> 실제 화면 네모 (글자 입력칸처럼 진짜 Swing 부품을 올릴 때 사용)
	protected Rectangle toReal( Rectangle v ) {
		double s = scale();
		double ox = ( getWidth() - W * s ) / 2, oy = ( getHeight() - H * s ) / 2;
		return new Rectangle( (int) ( ox + v.x * s ), (int) ( oy + v.y * s ), (int) ( v.width * s ), (int) ( v.height * s ) );
	}

	protected double screenScale() { return scale(); }

	// paint 안의 super.paint 가 이 메서드를 부른다 -> 여기서 확대한 뒤 자식 화면의 draw 를 부른다
	@Override
	protected void paintComponent( Graphics g0 ) {
		super.paintComponent( g0 );                 // 검은 배경
		Graphics2D g = (Graphics2D) g0.create();
		double s = scale();
		g.translate( ( getWidth() - W * s ) / 2, ( getHeight() - H * s ) / 2 );
		g.scale( s, s );
		g.clipRect( 0, 0, W, H );
		// 도트 그림이 뿌옇게 번지지 않도록 "가장 가까운 픽셀" 방식으로 늘린다
		g.setRenderingHint( RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR );
		g.setRenderingHint( RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON );
		draw( g );
		if ( game != null && game.cheat.isOpen() ) game.cheat.draw( g, mouse );   // 테스트 메뉴는 맨 위에
		g.dispose();
	}

	// 자식 화면이 채우는 부분
	protected void draw( Graphics2D g ) {}
	public void onClick( Point p )  {}
	public void onKey( KeyEvent e ) {}
	public void onShow()            {}
}
