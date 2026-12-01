// JAVA 프로그래밍 - https://codereading101.github.io/JAVA/
// 소스파일 - https://github.com/CodeReading101/JAVA/blob/main/src/move/ViewPanel.java
//
// [수정 내역] 수업 원본 ViewPanel(타이머로 update + repaint 를 반복하는 패널)을 칵테일 바의 모든 화면이 상속받는 부모로 고쳐 사용
//  [수정] package / 화면 크기 / 타이머 간격(100ms -> 16ms) / character 가 없을 때(null) 처리
//  [추가] 아래쪽 "추가" 표시 부분 : 화면 꽉 채우기(1280x720 을 모니터 크기로 확대), 마우스 좌표 변환, 클릭/키 전달
//  자식 화면(TitlePanel, BarPanel ...)은 draw / update / onClick / onKey / onShow 만 채우면 됩니다ㅏㅏㅏ

package cocktailbar;   // 이 파일이 cocktailbar 패키지에 속한다는 선언

import java.awt.*;   // Graphics2D, Point, Rectangle 같은 AWT 클래스
import java.awt.event.*;   // 마우스·키보드·타이머 이벤트 클래스
import javax.swing.*;   // JPanel, Timer 같은 Swing 클래스

// 뷰 패널
public class ViewPanel extends JPanel   // 모든 화면의 부모 클래스 (수업 원본). 화면 7개가 이 클래스를 상속함
{
	protected ObjectByKey character;   // 키로 움직이는 물체 (원본용, 이 게임에서는 null)
	protected Timer timer;   // 16ms 마다 화면을 다시 그리는 타이머

	// [추가] 게임 화면은 항상 1280 x 720 이라고 생각하고 그린다 (가상 화면)
	public static final int W = 1280, H = 720;   // 가상 화면 크기 1280 x 720 (모든 좌표의 기준)
	protected Game game;                                  // [추가] 화면 전환을 부탁할 게임 관리자
	protected Point mouse = new Point( -100, -100 );      // [추가] 마우스 위치 (1280x720 기준)

	public ViewPanel( ObjectByKey character ){   // 원본 생성자 : 움직일 물체를 받음
		// 키리스너에 방향키로 이동하는 캐릭터를 등록
		this.character = character;   // 물체 저장
		addKeyListener( character );   // 키 입력이 물체에게 가도록 연결
		setFocusable( true );   // 이 패널이 키 입력을 받을 수 있게 함
		requestFocus();   // 키보드 초점을 이 패널로 가져옴
		setPreferredSize( new Dimension( W, H ) );   // 원하는 패널 크기 1280 x 720

		// 주기적으로 활성화되는 타이머 등록
		// 16ms(1초에 약 60번)마다 아래 actionPerformed 를 부르는 타이머 (익명 클래스)
		timer = new Timer( 16, new ActionListener() {
		                	@Override
		                	public void actionPerformed( ActionEvent event ) {   // 타이머가 울릴 때마다 실행되는 메소드
		                		if ( !isShowing() ) return;                      // [추가] 보이는 화면만 움직인다
		                		if ( game != null ) game.transition.update();    // [추가] 화면 전환(커튼) 효과도 함께 진행
		                		if ( game != null && game.cheat.isOpen() ) { repaint(); return; }   // [추가] 테스트 메뉴가 열려 있으면 멈춤
		                		update();   // 각 화면의 update() : 위치, 시간 같은 값을 바꿈
		                		repaint();   // 다시 그려 달라고 부탁 -> paintComponent 가 불림
		                	}
		                });
		timer.start();   // 타이머 시작
	}

	// [추가] 칵테일 바 화면용 생성자 : 방향키 캐릭터 없이, 게임 관리자만 받는다
	public ViewPanel( Game game ) {   // 게임용 생성자 : 각 화면이 super(game) 으로 부름
		this( (ObjectByKey) null );   // 위 원본 생성자를 물체 없이 부름 (타이머, 키 설정이 여기서 됨)
		this.game = game;   // 게임 저장 (화면 전환, 데이터에 사용)
		setBackground( Color.BLACK );   // 남는 공간은 검은색
		MouseAdapter m = new MouseAdapter() {   // 마우스 이벤트를 받는 객체 (익명 클래스)
			@Override public void mousePressed( MouseEvent e ) {   // 마우스 버튼을 눌렀을 때
				mouse = toVirtual( e.getPoint() );   // 실제 창 좌표를 1280x720 좌표로 바꿔 저장
				if ( game.cheat.isOpen() ) { game.cheat.onClick( mouse ); return; }   // 테스트 메뉴가 먼저 받는다
				if ( !game.transition.isRunning() )      // 화면 전환 중에는 클릭 무시
					onClick( mouse );   // 지금 화면의 onClick 으로 넘김
			}
			// 마우스를 움직일 때 위치 갱신 (버튼 hover 용)
			@Override public void mouseMoved( MouseEvent e )   { mouse = toVirtual( e.getPoint() ); }
			// 끌 때도 위치 갱신 (흔들기에 사용)
			@Override public void mouseDragged( MouseEvent e ) { mouse = toVirtual( e.getPoint() ); }
		};
		addMouseListener( m );   // 클릭 이벤트 연결
		addMouseMotionListener( m );   // 움직임 이벤트 연결
	}

	// 최신 정보 업데이트
	protected void update() {   // 원본 update : 물체가 있으면 움직임 (화면마다 다시 정의함)
		if ( character != null ) character.move();   // 물체가 있으면 한 칸 이동
	}

	// 화면 출력
	@Override
	public void paint( Graphics g ){   // 원본 paint : 패널을 그리고 물체를 그림
		super.paint( g );   // 부모의 paint (paintComponent 를 부름)
		if ( character != null ) character.paint( g );   // 물체가 있으면 그림
		Toolkit.getDefaultToolkit().sync();             // [추가] 일부 컴퓨터에서 화면이 끊겨 보이는 것을 줄인다
	}

	// ==================================================================
	//  [추가] 화면 꽉 채우기
	//  1280x720 으로 그린 것을 비율을 지키며 모니터 크기만큼 늘린다 (남는 곳은 검은 띠)
	// ==================================================================
	private double scale() {   // 창 크기에 맞는 확대 배율 (가로/세로 중 작은 쪽)
		return Math.min( getWidth() / (double) W, getHeight() / (double) H );   // 예) 1920x1080 창이면 1.5
	}

	// 실제 마우스 좌표 -> 1280x720 기준 좌표
	private Point toVirtual( Point p ) {   // 실제 창 좌표 -> 1280x720 가상 좌표
		double s = scale();   // 배율
		double ox = ( getWidth() - W * s ) / 2, oy = ( getHeight() - H * s ) / 2;   // 화면을 가운데 두느라 생긴 왼쪽/위 여백
		return new Point( (int) ( ( p.x - ox ) / s ), (int) ( ( p.y - oy ) / s ) );   // 여백을 빼고 배율로 나눔
	}

	// 1280x720 기준 네모 -> 실제 화면 네모 (글자 입력칸처럼 진짜 Swing 부품을 올릴 때 사용)
	protected Rectangle toReal( Rectangle v ) {   // 가상 영역 -> 실제 창 영역 (입력칸 배치에 사용)
		double s = scale();   // 배율
		double ox = ( getWidth() - W * s ) / 2, oy = ( getHeight() - H * s ) / 2;   // 여백
		// 배율을 곱하고 여백을 더함
		return new Rectangle( (int) ( ox + v.x * s ), (int) ( oy + v.y * s ), (int) ( v.width * s ), (int) ( v.height * s ) );
	}

	protected double screenScale() { return scale(); }   // 배율을 밖에서 쓸 수 있게 돌려줌 (입력칸 글자 크기)

	// paint 안의 super.paint 가 이 메서드를 부른다 -> 여기서 확대한 뒤 자식 화면의 draw 를 부른다
	@Override
	protected void paintComponent( Graphics g0 ) {   // 화면을 그리는 메소드 (repaint 하면 Swing 이 부름)
		super.paintComponent( g0 );                 // 검은 배경
		Graphics2D g = (Graphics2D) g0.create();   // 붓을 복사해서 Graphics2D 로 (바꾼 설정이 밖으로 새지 않게)
		double s = scale();   // 배율
		g.translate( ( getWidth() - W * s ) / 2, ( getHeight() - H * s ) / 2 );   // 그림을 화면 가운데로 옮김
		g.scale( s, s );   // 배율만큼 확대 -> 이후 1280x720 좌표로 그리면 됨
		g.clipRect( 0, 0, W, H );   // 1280x720 밖에는 그려지지 않게 자름
		// 도트 그림이 뿌옇게 번지지 않도록 "가장 가까운 픽셀" 방식으로 늘린다
		// 확대할 때 도트가 뭉개지지 않게 (가장 가까운 색으로)
		g.setRenderingHint( RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR );
		// 글씨 가장자리를 부드럽게
		g.setRenderingHint( RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON );
		draw( g );   // 각 화면의 draw() 로 실제 그리기
		if ( game != null && game.cheat.isOpen() ) game.cheat.draw( g, mouse );   // 테스트 메뉴는 맨 위에
		g.dispose();   // 복사한 붓 정리
	}

	// 자식 화면이 채우는 부분
	protected void draw( Graphics2D g ) {}   // 각 화면이 다시 정의하는 그리기 메소드
	public void onClick( Point p )  {}   // 각 화면이 다시 정의하는 클릭 처리
	public void onKey( KeyEvent e ) {}   // 각 화면이 다시 정의하는 키 처리
	public void onShow()            {}   // 화면이 보이게 될 때 할 일 (Game.show 가 부름)
}
