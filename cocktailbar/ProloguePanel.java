package cocktailbar;

import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;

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
public class ProloguePanel extends ViewPanel
{
	private static final int PAGE_X = 290, PAGE_Y = 20;          // 만화 페이지 위치 (700 x 680)
	private static final int AUTO_NEXT = 170;                     // 클릭 안 해도 약 3초 뒤 다음 칸

	// 칸 모양 (페이지 안 좌표). 칸 사이 흰 틈(거터)이 생기도록 살짝 띄워 놓았다
	private static final Polygon[] PANELS = {
		poly( 0, 0,     350, 0,    335, 330,  0, 330 ),          // 1
		poly( 366, 0,   700, 0,    700, 330,  351, 330 ),        // 2
		poly( 0, 350,   335, 350,  350, 680,  0, 680 ),          // 3
		poly( 351, 350, 700, 350,  700, 680,  366, 680 ),        // 4
	};

	private final Rectangle skipBtn = new Rectangle( 1090, 20, 170, 50 );
	private int shown;          // 지금까지 나타난 칸 수 (1 ~ 4)
	private int frames;         // 마지막 칸이 나타난 뒤 지난 프레임

	public ProloguePanel( Game game )
	{
		super( game );
	}

	private static Polygon poly( int... xy )
	{
		Polygon p = new Polygon();
		for ( int i = 0; i < xy.length; i += 2 )
			p.addPoint( PAGE_X + xy[ i ], PAGE_Y + xy[ i + 1 ] );
		return p;
	}

	@Override
	public void onShow()
	{
		shown = 1;
		frames = 0;
	}

	@Override
	public void update()
	{
		frames++;
		if ( shown < PANELS.length && frames > AUTO_NEXT ) next();
	}

	private void next()
	{
		if ( shown < PANELS.length ) {
			shown++;
			frames = 0;
		} else if ( frames > 20 ) {
			game.openNameInput();
		}
	}

	@Override
	public void onClick( Point p )
	{
		if ( skipBtn.contains( p ) ) game.openNameInput();
		else next();
	}

	@Override
	public void onKey( KeyEvent e )
	{
		next();
	}

	@Override
	protected void draw( Graphics2D g )
	{
		g.setColor( new Color( 28, 22, 26 ) );
		g.fillRect( 0, 0, W, H );

		// 흰 종이
		g.setColor( new Color( 0, 0, 0, 120 ) );
		g.fillRect( PAGE_X - 4, PAGE_Y - 4, 728, 708 );
		g.setColor( new Color( 250, 248, 240 ) );
		g.fillRect( PAGE_X - 14, PAGE_Y - 12, 728, 704 );

		for ( int i = 0; i < shown; i++ ) {
			// 막 나타난 칸은 0.4초 동안 미끄러지며 나타난다 (짝수칸 왼쪽에서, 홀수칸 오른쪽에서)
			double a = ( i == shown - 1 ) ? Math.min( 1, frames / 25.0 ) : 1;
			int slide = (int) ( ( 1 - a ) * 60 ) * ( i % 2 == 0 ? -1 : 1 );
			drawPanel( g, i, slide, (float) a );
		}

		UI.button( g, skipBtn, "SKIP ▶▶", mouse, true );
		if ( shown == PANELS.length && frames > 30 && ( frames / 30 ) % 2 == 0 )
			UI.center( g, "클릭해서 계속", 1110, 690, 22, Color.WHITE );
		else if ( shown < PANELS.length )
			UI.text( g, "", 1110, 690, 18, new Color( 200, 190, 190 ) );
	}

	// 칸 하나 : 그림을 칸 모양으로 잘라서 그리고 검은 테두리
	private void drawPanel( Graphics2D g, int i, int slide, float alpha )
	{
		Polygon shape = new Polygon( PANELS[ i ].xpoints, PANELS[ i ].ypoints, PANELS[ i ].npoints );
		shape.translate( slide, 0 );
		Rectangle box = shape.getBounds();

		Composite oldComp = g.getComposite();
		g.setComposite( AlphaComposite.getInstance( AlphaComposite.SRC_OVER, alpha ) );

		// 그림을 칸의 네모 범위를 "꽉 채우도록" 늘린 뒤, 칸 모양으로 잘라 낸다
		BufferedImage img = UI.image( "prologue/prologue_" + ( i + 1 ) + ".png" );
		double s = Math.max( box.width / (double) img.getWidth(), box.height / (double) img.getHeight() );
		int iw = (int) ( img.getWidth() * s ), ih = (int) ( img.getHeight() * s );
		Shape oldClip = g.getClip();
		g.clip( shape );
		g.drawImage( img, box.x + ( box.width - iw ) / 2, box.y + ( box.height - ih ) / 2, iw, ih, null );
		g.setClip( oldClip );

		g.setColor( Color.BLACK );
		Stroke oldStroke = g.getStroke();
		g.setStroke( new BasicStroke( 5, BasicStroke.CAP_SQUARE, BasicStroke.JOIN_MITER ) );
		g.drawPolygon( shape );
		g.setStroke( oldStroke );
		g.setComposite( oldComp );
	}
}
