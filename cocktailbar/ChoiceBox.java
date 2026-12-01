package cocktailbar;

import java.awt.*;
import java.util.Random;

// ===================================================================
//  선택지 창 (참고 사진 1번 스타일)
// ===================================================================
//  - 붓으로 칠한 듯 거친 테두리의 검은 띠
//  - 맨 위 작은 제목, 아래로 선택지들
//  - 마우스를 올린 선택지는 초록 띠로 강조되고, 아래에 분홍색 설명이 뜬다
public class ChoiceBox
{
	private String title = "";
	private String[] options = {};
	private String[] notes;               // 선택지별 설명 (없으면 null)
	private Rectangle area = new Rectangle();
	private Rectangle[] rects = {};
	private Polygon rough;                // 거친 테두리 모양

	private static final int WIDTH = 820, ROW = 56;

	public void set( String title, String[] options, String[] notes )
	{
		this.title = title;
		this.options = options;
		this.notes = notes;

		int h = 76 + options.length * ROW + 56;
		area = new Rectangle( ( 1280 - WIDTH ) / 2, Math.max( 60, ( 540 - h ) / 2 ), WIDTH, h );
		rects = new Rectangle[ options.length ];
		for ( int i = 0; i < options.length; i++ )
			rects[ i ] = new Rectangle( area.x + 40, area.y + 70 + i * ROW, WIDTH - 80, ROW - 10 );

		// 테두리를 들쭉날쭉하게 (같은 모양이 나오도록 seed 고정)
		Random r = new Random( title.hashCode() );
		rough = new Polygon();
		for ( int x = area.x; x <= area.x + area.width; x += 16 ) rough.addPoint( x, area.y + r.nextInt( 10 ) - 5 );
		for ( int y = area.y; y <= area.y + area.height; y += 16 ) rough.addPoint( area.x + area.width + r.nextInt( 14 ) - 7, y );
		for ( int x = area.x + area.width; x >= area.x; x -= 16 ) rough.addPoint( x, area.y + area.height + r.nextInt( 10 ) - 5 );
		for ( int y = area.y + area.height; y >= area.y; y -= 16 ) rough.addPoint( area.x + r.nextInt( 14 ) - 7, y );
	}

	// 클릭한 선택지 번호 (없으면 -1)
	public int hit( Point p )
	{
		for ( int i = 0; i < rects.length; i++ )
			if ( rects[ i ].contains( p ) )
				return i;
		return -1;
	}

	public void draw( Graphics2D g, Point mouse )
	{
		// 배경을 살짝 어둡게
		g.setColor( new Color( 0, 0, 0, 90 ) );
		g.fillRect( 0, 0, 1280, 720 );

		// 거친 검은 띠
		g.setColor( new Color( 8, 6, 8, 245 ) );
		g.fillPolygon( rough );
		g.setColor( new Color( 60, 56, 58 ) );
		g.drawPolygon( rough );

		// 제목 + 양옆 장식선
		g.setFont( UI.font( 22 ) );
		int tw = g.getFontMetrics().stringWidth( title );
		int cx = area.x + area.width / 2;
		g.setColor( new Color( 120, 116, 118 ) );
		g.fillRect( area.x + 40, area.y + 34, cx - tw / 2 - area.x - 56, 2 );
		g.fillRect( cx + tw / 2 + 16, area.y + 34, area.x + area.width - 40 - ( cx + tw / 2 + 16 ), 2 );
		UI.text( g, title, cx - tw / 2, area.y + 42, 22, new Color( 225, 220, 220 ) );

		// 선택지
		int hover = hit( mouse );
		for ( int i = 0; i < options.length; i++ ) {
			Rectangle r = rects[ i ];
			if ( i == hover ) {
				g.setColor( new Color( 20, 90, 50 ) );
				g.fillRect( r.x - 3, r.y - 3, r.width + 6, r.height + 6 );
				g.setPaint( new GradientPaint( 0, r.y, new Color( 60, 190, 110 ), 0, r.y + r.height, new Color( 30, 140, 75 ) ) );
				g.fillRect( r.x, r.y, r.width, r.height );
				g.setColor( new Color( 150, 255, 190 ) );
				g.fillRect( r.x, r.y, r.width, 2 );
			} else {
				g.setColor( new Color( 40, 36, 38 ) );
				g.fillRect( r.x, r.y + r.height - 2, r.width, 2 );
			}
			g.setFont( UI.font( 22 ) );
			int w = g.getFontMetrics().stringWidth( options[ i ] );
			UI.text( g, options[ i ], r.x + ( r.width - w ) / 2, r.y + r.height / 2 + 8, 22,
			         i == hover ? Color.WHITE : new Color( 200, 196, 198 ) );
		}

		// 마우스 올린 선택지의 설명 (분홍 글씨)
		if ( hover >= 0 && notes != null && hover < notes.length && notes[ hover ] != null ) {
			g.setFont( UI.font( 20 ) );
			int w = g.getFontMetrics().stringWidth( notes[ hover ] );
			UI.text( g, notes[ hover ], cx - w / 2, area.y + area.height - 22, 20, UI.PINK );
		}
	}
}
