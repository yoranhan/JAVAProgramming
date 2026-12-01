package cocktailbar;   // 이 파일이 cocktailbar 패키지에 속한다는 선언

import java.awt.*;   // Polygon, Rectangle, Color 같은 AWT 클래스

// ===================================================================
//  테스트용 메뉴 (` 키)
// ===================================================================
//  게임 진행 중(바 / 제조 / 결산 화면)에 ` 키(숫자 1 왼쪽)를 누르면 열리고, 다시 누르면 닫힌다.
//  - 엔딩 카드 A / B / C : 누르면 그 엔딩을 바로 볼 수 있다 (저장 기록은 지우지 않음)
//  - 돈 +100,000원 버튼
//  메뉴가 열려 있는 동안은 게임이 잠깐 멈춘다. (ViewPanel 이 update 를 건너뛴다)
public class CheatMenu   // 테스트용 메뉴 (` 키로 열고 닫음)
{
	private boolean open;   // 메뉴가 열려 있는지
	private String toast = "";   // 아래에 잠깐 보일 알림 글
	private int toastFrames;   // 알림이 남은 시간(프레임)
	private final Game game;   // 게임 본체 (엔딩 보기, 돈 더하기에 사용)

	// 카드 3장 : 손으로 그린 종이처럼 조금씩 기울어진 네 모서리 (가운데 기준 좌표)
	// 카드 3장의 꼭짓점 x (가운데 기준)
	private static final int[][] CARD_X = { { -125, 125, 127, 115, -125 }, { -95, 85, 120, -105 }, { -125, 70, 130, -70 } };
	// 카드 3장의 꼭짓점 y (가운데 기준)
	private static final int[][] CARD_Y = { { -130, -132, -92, 130, 66 },  { -135, -131, 137, 95 }, { -140, -150, 150, 115 } };
	private static final int[] CARD_CX = { 330, 640, 950 };   // 카드 가운데 x
	private static final int CARD_CY = 300;   // 카드 가운데 y
	// 카드 -> 엔딩 종류 (A 부자, B 결혼, C 파산)
	private static final char[] TYPE = { EndingPanel.RICH, EndingPanel.MARRY, EndingPanel.BANKRUPT };
	private static final String[] NAME = { "부자 엔딩", "결혼 엔딩", "파산 엔딩" };   // 카드 아래 이름
	private final Rectangle moneyBtn = new Rectangle( 520, 520, 240, 56 );   // 돈 버튼 위치

	public CheatMenu( Game game )   // 생성자 (Game 이 하나 만듦)
	{
		this.game = game;   // 게임 저장
	}

	public boolean isOpen()  { return open; }   // 열려 있는지 (ViewPanel 이 보고 게임을 멈춤)
	public void toggle()     { open = !open; toastFrames = 0; }   // 열기/닫기 바꾸기 (` 키)

	private Polygon card( int i )   // i 번 카드의 실제 화면 모양을 만드는 메소드
	{
		Polygon p = new Polygon();   // 빈 다각형
		for ( int k = 0; k < CARD_X[ i ].length; k++ )   // 꼭짓점을 하나씩
			p.addPoint( CARD_CX[ i ] + CARD_X[ i ][ k ], CARD_CY + CARD_Y[ i ][ k ] );   // 가운데 좌표를 더해서 추가
		return p;   // 완성된 카드 모양
	}

	public void onClick( Point p )   // 메뉴 위 클릭 처리
	{
		for ( int i = 0; i < 3; i++ )   // 카드 3장을 보면서
			if ( card( i ).contains( p ) ) {   // 클릭한 곳이 카드 안이면
				open = false;   // 메뉴를 닫고
				game.previewEnding( TYPE[ i ] );   // 그 엔딩 화면으로 (저장은 그대로)
				return;   // 더 볼 필요 없음
			}
		if ( moneyBtn.contains( p ) ) {   // 돈 버튼을 눌렀으면
			game.data().money += 100_000;   // 돈 +100,000원
			toast = "+100,000원  (가진 돈 " + UI.won( game.data().money ) + ")";   // 알림 글
			toastFrames = 90;   // 90프레임(1.5초) 동안 보임
		}
	}

	public void draw( Graphics2D g, Point mouse )   // 메뉴 그리기 (메뉴가 열리면 ViewPanel 이 화면 위에 그려 줌)
	{
		if ( toastFrames > 0 ) toastFrames--;   // 알림 시간 줄이기 (게임이 멈춰 있어서 draw 에서 셈)
		g.setColor( new Color( 0, 0, 0, 185 ) );   // 반투명 검정
		g.fillRect( 0, 0, ViewPanel.W, ViewPanel.H );   // 화면 전체를 어둡게
		UI.center( g, "테스트 메뉴", ViewPanel.W / 2, 90, 36, UI.GOLD );   // 제목
		UI.center( g, "엔딩 카드   ·   ` 키로 닫기", ViewPanel.W / 2, 126, 18, UI.CREAM );   // 안내 글

		for ( int i = 0; i < 3; i++ ) {   // 카드 3장을 하나씩
			Polygon shape = card( i );   // 카드 모양
			boolean hover = shape.contains( mouse );   // 마우스가 카드 위에 있는지
			g.setColor( new Color( 250, 246, 236 ) );   // 종이 색
			g.fillPolygon( shape );   // 카드 칠하기
			g.setColor( hover ? UI.GOLD : new Color( 30, 24, 26 ) );   // 마우스가 올라가면 금색 테두리
			// 테두리 굵기 (올라가면 6, 아니면 4)
			g.setStroke( new BasicStroke( hover ? 6 : 4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND ) );
			g.drawPolygon( shape );   // 테두리 그리기
			g.setStroke( new BasicStroke( 1 ) );   // 선 굵기 원래대로
			g.setFont( UI.font( 96 ) );   // 큰 글꼴
			String letter = String.valueOf( TYPE[ i ] );   // 'A' / 'B' / 'C' 글자
			int w = g.getFontMetrics().stringWidth( letter );   // 글자 폭 (가운데 정렬용)
			g.setColor( new Color( 30, 24, 26 ) );   // 글자 색
			g.drawString( letter, CARD_CX[ i ] - w / 2, CARD_CY + 30 );   // 카드 가운데에 큰 글자
			g.setFont( UI.font( 20 ) );   // 작은 글꼴
			int w2 = g.getFontMetrics().stringWidth( NAME[ i ] );   // 이름 폭
			g.drawString( NAME[ i ], CARD_CX[ i ] - w2 / 2, CARD_CY + 75 );   // 큰 글자 아래에 엔딩 이름
		}

		UI.button( g, moneyBtn, "돈 +100,000원", mouse, true );   // 돈 버튼
		if ( toastFrames > 0 )   // 알림 시간이 남아 있으면
			UI.center( g, toast, ViewPanel.W / 2, 620, 22, UI.GOLD );   // 알림 글 표시
	}
}
