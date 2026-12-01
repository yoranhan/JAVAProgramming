package cocktailbar;

import java.awt.*;

// ===================================================================
//  테스트용 메뉴 (` 키)
// ===================================================================
//  게임 진행 중(바 / 제조 / 결산 화면)에 ` 키(숫자 1 왼쪽)를 누르면 열리고, 다시 누르면 닫힌다.
//  - 엔딩 카드 A / B / C : 누르면 그 엔딩을 바로 볼 수 있다 (저장 기록은 지우지 않음)
//  - 돈 +100,000원 버튼
//  메뉴가 열려 있는 동안은 게임이 잠깐 멈춘다. (ViewPanel 이 update 를 건너뛴다)
public class CheatMenu
{
	private boolean open;
	private String toast = "";
	private int toastFrames;
	private final Game game;

	// 카드 3장 : 손으로 그린 종이처럼 조금씩 기울어진 네 모서리 (가운데 기준 좌표)
	private static final int[][] CARD_X = { { -125, 125, 127, 115, -125 }, { -95, 85, 120, -105 }, { -125, 70, 130, -70 } };
	private static final int[][] CARD_Y = { { -130, -132, -92, 130, 66 },  { -135, -131, 137, 95 }, { -140, -150, 150, 115 } };
	private static final int[] CARD_CX = { 330, 640, 950 };
	private static final int CARD_CY = 300;
	private static final char[] TYPE = { EndingPanel.RICH, EndingPanel.MARRY, EndingPanel.BANKRUPT };
	private static final String[] NAME = { "부자 엔딩", "결혼 엔딩", "파산 엔딩" };
	private final Rectangle moneyBtn = new Rectangle( 520, 520, 240, 56 );

	public CheatMenu( Game game )
	{
		this.game = game;
	}

	public boolean isOpen()  { return open; }
	public void toggle()     { open = !open; toastFrames = 0; }

	private Polygon card( int i )
	{
		Polygon p = new Polygon();
		for ( int k = 0; k < CARD_X[ i ].length; k++ )
			p.addPoint( CARD_CX[ i ] + CARD_X[ i ][ k ], CARD_CY + CARD_Y[ i ][ k ] );
		return p;
	}

	public void onClick( Point p )
	{
		for ( int i = 0; i < 3; i++ )
			if ( card( i ).contains( p ) ) {
				open = false;
				game.previewEnding( TYPE[ i ] );
				return;
			}
		if ( moneyBtn.contains( p ) ) {
			game.data().money += 100_000;
			toast = "+100,000원  (가진 돈 " + UI.won( game.data().money ) + ")";
			toastFrames = 90;
		}
	}

	public void draw( Graphics2D g, Point mouse )
	{
		if ( toastFrames > 0 ) toastFrames--;
		g.setColor( new Color( 0, 0, 0, 185 ) );
		g.fillRect( 0, 0, ViewPanel.W, ViewPanel.H );
		UI.center( g, "테스트 메뉴", ViewPanel.W / 2, 90, 36, UI.GOLD );
		UI.center( g, "엔딩 카드   ·   ` 키로 닫기", ViewPanel.W / 2, 126, 18, UI.CREAM );

		for ( int i = 0; i < 3; i++ ) {
			Polygon shape = card( i );
			boolean hover = shape.contains( mouse );
			g.setColor( new Color( 250, 246, 236 ) );
			g.fillPolygon( shape );
			g.setColor( hover ? UI.GOLD : new Color( 30, 24, 26 ) );
			g.setStroke( new BasicStroke( hover ? 6 : 4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND ) );
			g.drawPolygon( shape );
			g.setStroke( new BasicStroke( 1 ) );
			g.setFont( UI.font( 96 ) );
			String letter = String.valueOf( TYPE[ i ] );
			int w = g.getFontMetrics().stringWidth( letter );
			g.setColor( new Color( 30, 24, 26 ) );
			g.drawString( letter, CARD_CX[ i ] - w / 2, CARD_CY + 30 );
			g.setFont( UI.font( 20 ) );
			int w2 = g.getFontMetrics().stringWidth( NAME[ i ] );
			g.drawString( NAME[ i ], CARD_CX[ i ] - w2 / 2, CARD_CY + 75 );
		}

		UI.button( g, moneyBtn, "돈 +100,000원", mouse, true );
		if ( toastFrames > 0 )
			UI.center( g, toast, ViewPanel.W / 2, 620, 22, UI.GOLD );
	}
}
