package cocktailbar;   // 이 파일이 cocktailbar 패키지에 속한다는 선언

import java.awt.*;   // Graphics2D, Polygon, Color 같은 AWT 클래스를 쓰겠다는 선언
import javax.swing.JComponent;   // 직접 그리는 부품의 부모 클래스(JComponent)

// ===================================================================
//  화면 전환 연출 (커튼 효과)
// ===================================================================
//  양옆에서 비스듬한 검은 판이 닫혔다가(가운데에 "MIX!" 같은 글씨) 다시 열림
//  완전히 닫힌 순간에 실제 화면(카드)을 바꾼다. -> 화면이 툭 바뀌지 않고 자연스럽게 고?귀?하게!~
//  프레임의 "유리판(GlassPane)"으로 쓰여서 모든 화면 위에 덮어 그려짐
public class TransitionPane extends JComponent   // 화면 전환 커튼 (창의 GlassPane 으로 모든 화면 위에 덮임)
{
	private static final double SPEED = 0.07;   // 한 프레임에 움직이는 양 (약 0.25초씩 닫힘/열림)

	private double t;               // 0 = 완전히 열림, 1 = 완전히 닫힘
	private int phase;              // 0 쉬는 중, 1 닫히는 중, 2 열리는 중
	private int hold;               // 닫힌 채로 잠깐 멈춰 있는 시간
	private String label = "";   // 커튼 가운데에 보일 글씨 ("1일차" 등)
	private Runnable action;        // 닫힌 순간에 할 일 (화면 바꾸기)

	public TransitionPane()   // 생성자
	{
		setOpaque( false );   // 배경을 투명하게 -> 커튼이 없는 곳은 아래 화면이 그대로 보임
	}

	public boolean isRunning() { return phase != 0; }   // 전환 중인지 확인 (ViewPanel 이 이걸 보고 클릭을 막음)

	// 전환 시작
	public void start( String label, Runnable action )   // 전환 시작 (Game.wipeTo 가 부름)
	{
		this.label = label;   // 가운데 글씨 저장
		this.action = action;   // 닫힌 순간에 할 일 저장 (보통 game.show(화면))
		phase = 1;   // 닫히는 단계로
		hold = 14;   // 닫힌 채로 14프레임(약 0.2초) 멈춤
		setVisible( true );   // 커튼을 보이게 함
	}

	public void update()   // 매 프레임 커튼 위치를 바꾸는 메소드 (ViewPanel 타이머가 부름)
	{
		if ( phase != 0 ) repaint();           // 전환 중일 때만 다시 그린다
		if ( phase == 1 ) {   // 닫히는 중이면
			t += SPEED;   // 조금씩 닫음
			if ( t >= 1 ) {   // 다 닫혔으면
				t = 1;   // 1을 넘지 않게 고정
				if ( hold-- <= 0 ) {   // 멈춤 시간이 다 지나면
					if ( action != null ) action.run();   // 화면 바꾸기
					phase = 2;   // 열리는 단계로
				}
			}
		} else if ( phase == 2 ) {   // 열리는 중이면
			t -= SPEED;   // 조금씩 엶
			if ( t <= 0 ) {   // 다 열렸으면
				t = 0;   // 0 아래로 내려가지 않게 고정
				phase = 0;   // 쉬는 단계로
				setVisible( false );   // 커튼을 숨김
			}
		}
	}

	@Override
	protected void paintComponent( Graphics g0 )   // 커튼을 그리는 메소드 (Swing 이 부름)
	{
		if ( t <= 0 ) return;   // 완전히 열려 있으면 그릴 것이 없음
		Graphics2D g = (Graphics2D) g0;   // 더 많은 기능이 있는 Graphics2D 로 형변환
		int w = getWidth(), h = getHeight();   // 창의 실제 크기 (가상 화면이 아니라 모니터 크기)
		double e = t * t * ( 3 - 2 * t );                // 부드럽게 (ease)
		int half = (int) ( ( w / 2 + h * 0.3 ) * e );   // 왼쪽 커튼이 덮는 폭
		int slant = (int) ( h * 0.3 );   // 커튼 끝을 비스듬하게 만드는 기울기

		// 왼쪽 판 / 오른쪽 판 (비스듬하게)
		// 왼쪽 커튼 모양 (사다리꼴)
		Polygon left = new Polygon( new int[] { 0, half, half - slant, 0 }, new int[] { 0, 0, h, h }, 4 );
		// 오른쪽 커튼 모양 (좌우 대칭)
		Polygon right = new Polygon( new int[] { w, w - half, w - half + slant, w }, new int[] { 0, 0, h, h }, 4 );
		g.setColor( new Color( 18, 12, 16 ) );   // 어두운 커튼 색
		g.fillPolygon( left );   // 왼쪽 커튼 칠하기
		g.fillPolygon( right );   // 오른쪽 커튼 칠하기
		// 금색 테두리 줄
		g.setColor( UI.GOLD );   // 커튼 끝선은 금색
		g.setStroke( new BasicStroke( Math.max( 3, h / 180f ) ) );   // 선 굵기 (화면 높이에 비례, 최소 3)
		g.drawLine( half, 0, half - slant, h );   // 왼쪽 커튼 끝선
		g.drawLine( w - half, 0, w - half + slant, h );   // 오른쪽 커튼 끝선

		// 완전히 닫혔을 때 가운데 글씨
		if ( t > 0.85 && !label.isEmpty() ) {   // 거의 다 닫혔고 글씨가 있으면 가운데 글씨 표시
			// 글씨 가장자리를 부드럽게
			g.setRenderingHint( RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON );
			g.setFont( UI.font( h / 9 ) );   // 화면 높이의 1/9 크기 글꼴
			int sw = g.getFontMetrics().stringWidth( label );   // 글씨 폭 (가운데 정렬용)
			g.setColor( new Color( 0, 0, 0, 160 ) );   // 그림자 색
			g.drawString( label, ( w - sw ) / 2 + 4, h / 2 + h / 30 + 4 );   // 그림자 글씨 (4픽셀 어긋나게)
			g.setColor( UI.GOLD );   // 금색
			g.drawString( label, ( w - sw ) / 2, h / 2 + h / 30 );   // 본 글씨
		}
	}
}
