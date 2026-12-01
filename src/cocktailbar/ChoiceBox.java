package cocktailbar;   // 이 파일이 cocktailbar 패키지에 속한다는 선언

import java.awt.*;   // Rectangle, Polygon, Color 같은 AWT 클래스
import java.util.Random;   // 무작위 수(Random)

// ===================================================================
//  선택지 창 (참고 사진 1번 스타일)
// ===================================================================
//  - 붓으로 칠한 듯 거친 테두리의 검은 띠
//  - 맨 위 작은 제목, 아래로 선택지들
//  - 마우스를 올린 선택지는 초록 띠로 강조되고, 아래에 분홍색 설명이 뜬다
public class ChoiceBox   // 선택지 창 클래스
{
	private String title = "";   // 창 맨 위 제목
	private String[] options = {};   // 보기 글자들
	private String[] notes;               // 선택지별 설명 (없으면 null)
	private Rectangle area = new Rectangle();   // 창 전체 영역
	private Rectangle[] rects = {};   // 보기마다 클릭할 수 있는 칸
	private Polygon rough;                // 거친 테두리 모양

	private static final int WIDTH = 820, ROW = 56;   // 창 폭, 보기 한 줄 높이

	public void set( String title, String[] options, String[] notes )   // 선택지 내용을 새로 정하는 메소드
	{
		this.title = title;   // 제목 저장
		this.options = options;   // 보기 저장
		this.notes = notes;   // 설명 저장

		int h = 76 + options.length * ROW + 56;   // 창 높이 = 제목 칸 + 보기 개수 × 줄 높이 + 설명 칸
		// 가로 가운데, 세로는 위쪽 화면 가운데에 놓음
		area = new Rectangle( ( 1280 - WIDTH ) / 2, Math.max( 60, ( 540 - h ) / 2 ), WIDTH, h );
		rects = new Rectangle[ options.length ];   // 보기 개수만큼 칸 배열
		for ( int i = 0; i < options.length; i++ )   // 보기마다
			// 위에서부터 한 줄씩 아래로 칸을 만듦
			rects[ i ] = new Rectangle( area.x + 40, area.y + 70 + i * ROW, WIDTH - 80, ROW - 10 );

		// 테두리를 들쭉날쭉하게 (같은 모양이 나오도록 seed 고정)
		Random r = new Random( title.hashCode() );   // 제목으로 seed 를 정해서 같은 제목이면 같은 모양
		rough = new Polygon();   // 빈 다각형
		// 위쪽 변 : 16픽셀마다 점을 위아래로 조금씩 흔듦
		for ( int x = area.x; x <= area.x + area.width; x += 16 ) rough.addPoint( x, area.y + r.nextInt( 10 ) - 5 );
		// 오른쪽 변
		for ( int y = area.y; y <= area.y + area.height; y += 16 ) rough.addPoint( area.x + area.width + r.nextInt( 14 ) - 7, y );
		// 아래쪽 변
		for ( int x = area.x + area.width; x >= area.x; x -= 16 ) rough.addPoint( x, area.y + area.height + r.nextInt( 10 ) - 5 );
		// 왼쪽 변
		for ( int y = area.y + area.height; y >= area.y; y -= 16 ) rough.addPoint( area.x + r.nextInt( 14 ) - 7, y );
	}

	// 클릭한 선택지 번호 (없으면 -1)
	public int hit( Point p )   // 클릭한 보기 번호를 돌려줌
	{
		for ( int i = 0; i < rects.length; i++ )   // 보기 칸을 하나씩
			if ( rects[ i ].contains( p ) )   // 클릭한 곳이 칸 안이면
				return i;   // 그 번호
		return -1;   // 아무 보기도 아니면 -1
	}

	public void draw( Graphics2D g, Point mouse )   // 선택지 창 그리기
	{
		// 배경을 살짝 어둡게
		g.setColor( new Color( 0, 0, 0, 90 ) );   // 반투명 검정
		g.fillRect( 0, 0, 1280, 720 );   // 뒤 화면 전체를 살짝 어둡게

		// 거친 검은 띠
		g.setColor( new Color( 8, 6, 8, 245 ) );   // 거의 검정
		g.fillPolygon( rough );   // 거친 띠 칠하기
		g.setColor( new Color( 60, 56, 58 ) );   // 테두리 색
		g.drawPolygon( rough );   // 테두리 그리기

		// 제목 + 양옆 장식선
		g.setFont( UI.font( 22 ) );   // 제목 글꼴
		int tw = g.getFontMetrics().stringWidth( title );   // 제목 폭
		int cx = area.x + area.width / 2;   // 창 가운데 x
		g.setColor( new Color( 120, 116, 118 ) );   // 장식선 색
		g.fillRect( area.x + 40, area.y + 34, cx - tw / 2 - area.x - 56, 2 );   // 제목 왼쪽 장식선
		// 제목 오른쪽 장식선
		g.fillRect( cx + tw / 2 + 16, area.y + 34, area.x + area.width - 40 - ( cx + tw / 2 + 16 ), 2 );
		UI.text( g, title, cx - tw / 2, area.y + 42, 22, new Color( 225, 220, 220 ) );   // 가운데에 제목

		// 선택지
		int hover = hit( mouse );   // 마우스가 올라간 보기 번호
		for ( int i = 0; i < options.length; i++ ) {   // 보기를 하나씩
			Rectangle r = rects[ i ];   // 이 보기의 칸
			if ( i == hover ) {   // 마우스가 올라간 보기면
				g.setColor( new Color( 20, 90, 50 ) );   // 진한 초록 테두리
				g.fillRect( r.x - 3, r.y - 3, r.width + 6, r.height + 6 );   // 테두리 칠하기
				// 위아래 초록 그라데이션
				g.setPaint( new GradientPaint( 0, r.y, new Color( 60, 190, 110 ), 0, r.y + r.height, new Color( 30, 140, 75 ) ) );
				g.fillRect( r.x, r.y, r.width, r.height );   // 칸 칠하기
				g.setColor( new Color( 150, 255, 190 ) );   // 밝은 초록
				g.fillRect( r.x, r.y, r.width, 2 );   // 윗줄 하이라이트
			} else {   // 나머지 보기는
				g.setColor( new Color( 40, 36, 38 ) );   // 어두운 색
				g.fillRect( r.x, r.y + r.height - 2, r.width, 2 );   // 얇은 밑줄만
			}
			g.setFont( UI.font( 22 ) );   // 보기 글꼴
			int w = g.getFontMetrics().stringWidth( options[ i ] );   // 보기 글자 폭
			// 칸 가운데에 보기 글자 (올라가면 흰색)
			UI.text( g, options[ i ], r.x + ( r.width - w ) / 2, r.y + r.height / 2 + 8, 22,
			         i == hover ? Color.WHITE : new Color( 200, 196, 198 ) );
		}

		// 마우스 올린 선택지의 설명 (분홍 글씨)
		// 올라간 보기에 설명이 있으면
		if ( hover >= 0 && notes != null && hover < notes.length && notes[ hover ] != null ) {
			g.setFont( UI.font( 20 ) );   // 설명 글꼴
			int w = g.getFontMetrics().stringWidth( notes[ hover ] );   // 설명 글자 폭
			// 창 아래쪽 가운데에 분홍 글씨로 설명
			UI.text( g, notes[ hover ], cx - w / 2, area.y + area.height - 22, 20, UI.PINK );
		}
	}
}
