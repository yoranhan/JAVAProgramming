package cocktailbar;   // 이 파일이 cocktailbar 패키지에 속한다는 선언

import java.awt.*;   // Polygon, Rectangle, Color 같은 AWT 클래스
import java.awt.event.KeyEvent;   // 키 이벤트
import java.awt.image.BufferedImage;   // 그림 한 장

// ===================================================================
//  프롤로그 (만화책 4칸)
// ===================================================================
//  정사각형 그림 4장에 맞춘 2 x 2 칸 (가운데 세로 틈이 살짝 기울어 있다)
//   ┌─────┬─────┐
//   │  1  ╱  2  │
//   ├─────┼─────┤
//   │  3  ╲  4  │
//   └─────┴─────┘
//  1 -> 2 -> 3 -> 4 칸이 차례로 미끄러지며 나타난다. (클릭하면 바로 다음 칸)
//  오른쪽 위 [SKIP] 을 누르면 바로 이름 입력으로 넘어간다.
//
//  [이미지] texture/prologue/prologue_1.png ~ prologue_4.png  (사용자가 준 그림 4장, 500x500)
//           칸을 꽉 채우도록 자동으로 맞추고, 칸 밖은 조금 잘린다
//           4번 칸 오른쪽 위의 "AFTER TASTE" 글귀가 잘리지 않도록 칸을 거의 정사각형으로 만들었다
public class ProloguePanel extends ViewPanel   // 프롤로그(만화 4칸) 화면. ViewPanel 을 상속함
{
	private static final int PAGE_X = 290, PAGE_Y = 20;          // 만화 페이지 위치 (700 x 680)
	private static final int AUTO_NEXT = 170;                     // 클릭 안 해도 약 3초 뒤 다음 칸

	// 칸 모양 (페이지 안 좌표). 칸 사이 흰 틈(거터)이 생기도록 살짝 띄워 놓았다
	private static final Polygon[] PANELS = {   // 만화 칸 4개의 모양 (비스듬한 사각형)
		poly( 0, 0,     350, 0,    335, 330,  0, 330 ),          // 1
		poly( 366, 0,   700, 0,    700, 330,  351, 330 ),        // 2
		poly( 0, 350,   335, 350,  350, 680,  0, 680 ),          // 3
		poly( 351, 350, 700, 350,  700, 680,  366, 680 ),        // 4
	};

	private final Rectangle skipBtn = new Rectangle( 1090, 20, 170, 50 );   // SKIP 버튼 위치
	private int shown;          // 지금까지 나타난 칸 수 (1 ~ 4)
	private int frames;         // 마지막 칸이 나타난 뒤 지난 프레임

	public ProloguePanel( Game game )   // 생성자
	{
		super( game );   // 부모(ViewPanel) 생성자
	}

	private static Polygon poly( int... xy )   // 페이지 기준 좌표를 받아 칸 모양을 만드는 메소드 (가변 인자)
	{
		Polygon p = new Polygon();   // 빈 다각형
		for ( int i = 0; i < xy.length; i += 2 )   // 두 개씩 (x, y) 로 읽어서
			p.addPoint( PAGE_X + xy[ i ], PAGE_Y + xy[ i + 1 ] );   // 페이지 위치를 더해 꼭짓점 추가
		return p;   // 완성된 칸
	}

	@Override
	public void onShow()   // 이 화면이 보일 때마다
	{
		shown = 1;   // 첫 칸부터
		frames = 0;   // 시간 초기화
	}

	@Override
	public void update()   // 매 프레임
	{
		frames++;   // 시간 증가
		if ( shown < PANELS.length && frames > AUTO_NEXT ) next();   // 아직 칸이 남았고 3초가 지나면 다음 칸
	}

	private void next()   // 다음으로 넘기기
	{
		if ( shown < PANELS.length ) {   // 아직 칸이 남았으면
			shown++;   // 한 칸 더 보여 줌
			frames = 0;   // 시간 초기화
		} else if ( frames > 20 ) {   // 다 보였고 조금 지났으면
			game.openNameInput();   // 이름 입력 화면으로
		}
	}

	@Override
	public void onClick( Point p )   // 클릭 처리
	{
		if ( skipBtn.contains( p ) ) game.openNameInput();   // SKIP 을 누르면 바로 이름 입력으로
		else next();   // 아니면 다음 칸
	}

	@Override
	public void onKey( KeyEvent e )   // 아무 키나 누르면
	{
		next();   // 다음 칸
	}

	@Override
	protected void draw( Graphics2D g )   // 화면 그리기
	{
		g.setColor( new Color( 28, 22, 26 ) );   // 어두운 배경색
		g.fillRect( 0, 0, W, H );   // 화면 전체 칠하기

		// 흰 종이
		g.setColor( new Color( 0, 0, 0, 120 ) );   // 그림자 색
		g.fillRect( PAGE_X - 4, PAGE_Y - 4, 728, 708 );   // 페이지 그림자
		g.setColor( new Color( 250, 248, 240 ) );   // 종이 색
		g.fillRect( PAGE_X - 14, PAGE_Y - 12, 728, 704 );   // 페이지 칠하기

		for ( int i = 0; i < shown; i++ ) {   // 지금까지 나온 칸만
			// 막 나타난 칸은 0.4초 동안 미끄러지며 나타난다 (짝수칸 왼쪽에서, 홀수칸 오른쪽에서)
			// 마지막 칸은 0 -> 1 로 서서히 나타남, 나머지는 그대로
			double a = ( i == shown - 1 ) ? Math.min( 1, frames / 25.0 ) : 1;
			// 나타날 때 옆에서 미끄러져 들어옴 (짝수 칸은 왼쪽, 홀수 칸은 오른쪽에서)
			int slide = (int) ( ( 1 - a ) * 60 ) * ( i % 2 == 0 ? -1 : 1 );
			drawPanel( g, i, slide, (float) a );   // 칸 하나 그리기
		}

		UI.button( g, skipBtn, "SKIP ▶▶", mouse, true );   // SKIP 버튼
		if ( shown == PANELS.length && frames > 30 && ( frames / 30 ) % 2 == 0 )   // 다 나왔으면 30프레임마다 깜빡이며
			UI.center( g, "클릭해서 계속", 1110, 690, 22, Color.WHITE );   // "클릭해서 계속" 표시
		else if ( shown < PANELS.length )   // 아직 칸이 남았으면
			UI.text( g, "", 1110, 690, 18, new Color( 200, 190, 190 ) );   // 빈 글씨 (안내 글을 지운 자리)
	}

	// 칸 하나 : 그림을 칸 모양으로 잘라서 그리고 검은 테두리
	private void drawPanel( Graphics2D g, int i, int slide, float alpha )   // 만화 칸 하나를 그리는 메소드
	{
		// 원래 칸 모양을 복사
		Polygon shape = new Polygon( PANELS[ i ].xpoints, PANELS[ i ].ypoints, PANELS[ i ].npoints );
		shape.translate( slide, 0 );   // 미끄러지는 만큼 옮김
		Rectangle box = shape.getBounds();   // 칸을 감싸는 사각형

		Composite oldComp = g.getComposite();   // 원래 투명도 설정 기억
		g.setComposite( AlphaComposite.getInstance( AlphaComposite.SRC_OVER, alpha ) );   // 이 칸의 투명도 적용

		// 그림을 칸의 네모 범위를 "꽉 채우도록" 늘린 뒤, 칸 모양으로 잘라 낸다
		BufferedImage img = UI.image( "prologue/prologue_" + ( i + 1 ) + ".png" );   // 칸 그림 (prologue_1.png ~ 4.png)
		// 칸을 꽉 채우는 배율
		double s = Math.max( box.width / (double) img.getWidth(), box.height / (double) img.getHeight() );
		int iw = (int) ( img.getWidth() * s ), ih = (int) ( img.getHeight() * s );   // 확대한 그림 크기
		Shape oldClip = g.getClip();   // 원래 자르기 영역 기억
		g.clip( shape );   // 칸 모양 밖은 안 그려지게 자름
		// 칸 가운데에 그림
		g.drawImage( img, box.x + ( box.width - iw ) / 2, box.y + ( box.height - ih ) / 2, iw, ih, null );
		g.setClip( oldClip );   // 자르기 원래대로

		g.setColor( Color.BLACK );   // 검은 테두리
		Stroke oldStroke = g.getStroke();   // 원래 선 굵기 기억
		g.setStroke( new BasicStroke( 5, BasicStroke.CAP_SQUARE, BasicStroke.JOIN_MITER ) );   // 굵기 5 직각 선
		g.drawPolygon( shape );   // 칸 테두리 그리기
		g.setStroke( oldStroke );   // 선 굵기 원래대로
		g.setComposite( oldComp );   // 투명도 원래대로
	}
}
