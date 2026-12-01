package cocktailbar;

import java.awt.*;
import javax.swing.JComponent;

// ===================================================================
//  화면 전환 연출 (커튼 효과)
// ===================================================================
//  양옆에서 비스듬한 검은 판이 닫혔다가(가운데에 "MIX!" 같은 글씨) 다시 열린다.
//  완전히 닫힌 순간에 실제 화면(카드)을 바꾼다. -> 화면이 툭 바뀌지 않고 자연스럽다.
//  프레임의 "유리판(GlassPane)"으로 쓰여서 모든 화면 위에 덮어 그려진다.
public class TransitionPane extends JComponent
{
	private static final double SPEED = 0.07;   // 한 프레임에 움직이는 양 (약 0.25초씩 닫힘/열림)

	private double t;               // 0 = 완전히 열림, 1 = 완전히 닫힘
	private int phase;              // 0 쉬는 중, 1 닫히는 중, 2 열리는 중
	private int hold;               // 닫힌 채로 잠깐 멈춰 있는 시간
	private String label = "";
	private Runnable action;        // 닫힌 순간에 할 일 (화면 바꾸기)

	public TransitionPane()
	{
		setOpaque( false );
	}

	public boolean isRunning() { return phase != 0; }

	// 전환 시작
	public void start( String label, Runnable action )
	{
		this.label = label;
		this.action = action;
		phase = 1;
		hold = 14;
		setVisible( true );
	}

	public void update()
	{
		if ( phase != 0 ) repaint();           // 전환 중일 때만 다시 그린다
		if ( phase == 1 ) {
			t += SPEED;
			if ( t >= 1 ) {
				t = 1;
				if ( hold-- <= 0 ) {
					if ( action != null ) action.run();   // 화면 바꾸기
					phase = 2;
				}
			}
		} else if ( phase == 2 ) {
			t -= SPEED;
			if ( t <= 0 ) {
				t = 0;
				phase = 0;
				setVisible( false );
			}
		}
	}

	@Override
	protected void paintComponent( Graphics g0 )
	{
		if ( t <= 0 ) return;
		Graphics2D g = (Graphics2D) g0;
		int w = getWidth(), h = getHeight();
		double e = t * t * ( 3 - 2 * t );                // 부드럽게 (ease)
		int half = (int) ( ( w / 2 + h * 0.3 ) * e );
		int slant = (int) ( h * 0.3 );

		// 왼쪽 판 / 오른쪽 판 (비스듬하게)
		Polygon left = new Polygon( new int[] { 0, half, half - slant, 0 }, new int[] { 0, 0, h, h }, 4 );
		Polygon right = new Polygon( new int[] { w, w - half, w - half + slant, w }, new int[] { 0, 0, h, h }, 4 );
		g.setColor( new Color( 18, 12, 16 ) );
		g.fillPolygon( left );
		g.fillPolygon( right );
		// 금색 테두리 줄
		g.setColor( UI.GOLD );
		g.setStroke( new BasicStroke( Math.max( 3, h / 180f ) ) );
		g.drawLine( half, 0, half - slant, h );
		g.drawLine( w - half, 0, w - half + slant, h );

		// 완전히 닫혔을 때 가운데 글씨
		if ( t > 0.85 && !label.isEmpty() ) {
			g.setRenderingHint( RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON );
			g.setFont( UI.font( h / 9 ) );
			int sw = g.getFontMetrics().stringWidth( label );
			g.setColor( new Color( 0, 0, 0, 160 ) );
			g.drawString( label, ( w - sw ) / 2 + 4, h / 2 + h / 30 + 4 );
			g.setColor( UI.GOLD );
			g.drawString( label, ( w - sw ) / 2, h / 2 + h / 30 );
		}
	}
}
