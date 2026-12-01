package cocktailbar;   // 이 파일이 cocktailbar 패키지에 속한다는 선언

import java.awt.*;   // Graphics2D, Color, Composite 같은 AWT 클래스
import java.awt.event.KeyEvent;   // 키 이벤트
import java.awt.image.BufferedImage;   // 그림 한 장

// ===================================================================
//  시작 화면 (네온 전광판 "AFTER TASTE")
// ===================================================================
//  1) 벽돌 벽이 오른쪽에서 왼쪽으로 천천히 흐른다 (끝없이 반복)
//  2) 오른쪽 위에서 주황빛이 잔잔하게 내려오고, 작은 불빛 먼지가 떠다닌다
//  3) 네온은 꺼진 채로 시작 -> 3번 깜빡이다가 켜진다
//  4) 켜진 뒤 : 글씨(AFTER TASTE)는 계속 켜져 있고, 칵테일 잔은 "다 켜짐 <-> 잔만 켜짐" 을 반복
//  5) "아무 버튼을 눌러 영업 시작" 글씨가 스르륵 사라졌다 나타났다를 반복
//
//  [최적화] 무거운 일은 처음 한 번만 한다
//   - 벽돌 그림은 화면 높이에 맞춰 한 번만 줄여 두고, 매 프레임 위치만 옮겨 그린다
//   - 주황 빛줄기도 한 장의 그림으로 미리 그려 두고, 매 프레임 투명도만 바꾼다
public class TitlePanel extends ViewPanel   // 시작 화면. ViewPanel 을 상속함
{
	// [이미지] texture/title/*.png  (사용자가 준 그림)
	//  sign_on / sign_off : AFTER TASTE 글씨 (켜짐 / 꺼짐)
	//  glass_on / glass_half / glass_off : 칵테일 잔 (다 켜짐 / 잔만 켜짐 / 꺼짐)
	//  brick : 벽돌 벽
	// 글씨 켜짐 / 꺼짐 그림 경로
	private static final String SIGN_ON = "title/sign_on.png", SIGN_OFF = "title/sign_off.png";
	// 잔 다 켜짐 / 잔만 켜짐 / 꺼짐 그림 경로
	private static final String GLASS_ON = "title/glass_on.png", GLASS_HALF = "title/glass_half.png", GLASS_OFF = "title/glass_off.png";

	private static final int LIGHT_ON = 100;       // 이 프레임부터 네온이 계속 켜져 있다 (약 1.7초)
	private static final int GLASS_SWAP = 45;      // 잔 그림이 바뀌는 간격 (프레임)
	private static final double WALL_SPEED = 0.4;  // 벽이 흐르는 속도 (프레임당 픽셀)

	private int frames;   // 화면이 보인 뒤 지난 프레임 수 (모든 애니메이션의 시계)
	private boolean asking;                       // 이어하기 선택지를 띄웠는가
	private final ChoiceBox choice = new ChoiceBox();   // 이어하기 / 처음부터 선택지 창

	private BufferedImage wall;                   // 벽돌 + 좌우 뒤집은 벽돌을 이어 붙인 띠 (이음새 없이 반복)
	private BufferedImage light;                  // 주황 빛줄기 (미리 그려 둔 한 장)

	// 떠다니는 불빛 먼지 14개 : x, y, 속도
	private final double[] dustX = new double[ 14 ], dustY = new double[ 14 ], dustSpeed = new double[ 14 ];

	public TitlePanel( Game game )   // 생성자
	{
		super( game );   // 부모(ViewPanel) 생성자
		for ( int i = 0; i < dustX.length; i++ ) {   // 먼지 14개를
			dustX[ i ] = Math.random() * W;   // 화면 안 무작위 x
			dustY[ i ] = Math.random() * H;   // 화면 안 무작위 y
			dustSpeed[ i ] = 0.2 + Math.random() * 0.4;   // 0.2 ~ 0.6 사이 무작위 속도
		}
	}

	@Override public void onShow() { asking = false; frames = 0; }   // 시작 화면이 보일 때마다 선택지를 닫고 시계를 0 으로

	@Override
	public void update()   // 매 프레임 (ViewPanel 타이머가 부름)
	{
		frames++;   // 시계 증가
		// 불빛 먼지 : 왼쪽 아래로 천천히 내려오다가 화면 밖으로 나가면 위에서 다시
		for ( int i = 0; i < dustX.length; i++ ) {   // 먼지를 하나씩
			dustX[ i ] -= dustSpeed[ i ] * 0.6;   // 왼쪽으로 조금
			dustY[ i ] += dustSpeed[ i ];   // 아래로
			if ( dustY[ i ] > H || dustX[ i ] < 0 ) {   // 화면 아래나 왼쪽 밖으로 나가면
				dustX[ i ] = 300 + Math.random() * ( W - 300 );   // 오른쪽 위쪽 아무 데서나
				dustY[ i ] = -10;   // 화면 위 밖에서 다시 시작
			}
		}
	}

	@Override
	public void onKey( KeyEvent e )   // 키를 눌렀을 때
	{
		if ( !asking ) pressAnything();   // 선택지가 안 떠 있으면 "아무 버튼" 처리
	}

	@Override
	public void onClick( Point p )   // 클릭했을 때
	{
		if ( !asking ) {   // 선택지가 안 떠 있으면
			pressAnything();   // "아무 버튼" 처리
			return;   // 끝
		}
		int i = choice.hit( p );   // 선택지 중 몇 번을 눌렀는지
		if ( i == 0 ) game.continueGame();   // 0번 = 이어하기
		else if ( i == 1 ) game.newGame();   // 1번 = 처음부터
	}

	private void pressAnything()   // "아무 버튼을 눌러 영업 시작" 처리
	{
		if ( frames < LIGHT_ON ) {                // 네온이 켜지는 중에 누르면 바로 켜진 상태로
			frames = LIGHT_ON;   // 바로 다 켜진 상태로 건너뜀
			return;   // 이번 클릭은 여기까지
		}
		if ( GameData.hasSave() ) {   // 저장 파일이 있으면
			asking = true;   // 선택지를 띄우고
			choice.set( "영업 준비",   // 선택지 제목
			            // 보기 2개 (저장된 날짜 표시)
			            new String[] { "이어하기  (" + GameData.savedDay() + "일차부터)", "처음부터 시작" },
			            new String[] { "저장된 가게로 돌아갑니다", "저장 기록을 지우고 새로 시작합니다" } );   // 보기별 설명
		} else {   // 저장 파일이 없으면
			game.newGame();   // 바로 새 게임 (프롤로그로)
		}
	}

	// 네온이 켜져 있는가 : 꺼짐 -> 3번 깜빡 -> 계속 켜짐
	private boolean neonLit()   // 시계가 이 구간 안이면 켜짐
	{
		return frames >= LIGHT_ON   // 1.7초가 지났으면 계속 켜짐, 아니면 아래 깜빡 구간에서만 켜짐
		    || ( frames >= 40 && frames < 46 )    // 깜빡 1
		    || ( frames >= 58 && frames < 63 )    // 깜빡 2
		    || ( frames >= 76 && frames < 86 );   // 깜빡 3
	}

	@Override
	protected void draw( Graphics2D g )   // 화면 그리기
	{
		if ( wall == null ) prepare();   // 처음 한 번만 벽돌 띠와 빛 그림을 만듦

		// 1) 벽돌 벽 : 띠를 왼쪽으로 밀면서 두 번 그려 끝없이 이어지게
		// 벽이 왼쪽으로 밀린 정도 (띠 폭을 넘으면 0 부터 다시)
		int offset = (int) ( frames * WALL_SPEED ) % wall.getWidth();
		g.drawImage( wall, -offset, 0, null );   // 띠를 한 번 그리고
		g.drawImage( wall, wall.getWidth() - offset, 0, null );   // 바로 오른쪽에 한 번 더 그려서 빈틈 없이 이어지게

		// 2) 주황 빛 : 투명도만 천천히 오르내린다 (잔잔하게 숨 쉬는 느낌)
		float glow = (float) ( 0.8 + 0.2 * Math.sin( frames * 0.02 ) );   // 0.6 ~ 1.0 사이로 천천히 오르내리는 투명도
		Composite old = g.getComposite();   // 원래 투명도 설정 기억
		g.setComposite( AlphaComposite.getInstance( AlphaComposite.SRC_OVER, glow ) );   // 투명도 적용
		g.drawImage( light, 0, 0, null );   // 미리 그려 둔 빛 그림
		g.setComposite( old );   // 투명도 원래대로

		// 3) 네온 전광판
		if ( neonLit() ) {   // 네온이 켜져 있으면
			g.drawImage( UI.image( SIGN_ON ), 0, 0, null );   // 켜진 글씨
			// 45프레임마다 다 켜짐 / 잔만 켜짐 을 번갈아 (켜지는 중엔 다 켜짐)
			boolean full = ( ( frames - LIGHT_ON ) / GLASS_SWAP ) % 2 == 0 || frames < LIGHT_ON;
			g.drawImage( UI.image( full ? GLASS_ON : GLASS_HALF ), 0, 0, null );   // 다 켜짐 -> 잔만 -> 다 켜짐 ...
		} else {   // 꺼져 있으면
			g.drawImage( UI.image( SIGN_OFF ), 0, 0, null );   // 꺼진 글씨
			g.drawImage( UI.image( GLASS_OFF ), 0, 0, null );   // 꺼진 잔
		}

		// 4) 불빛 먼지 (반짝반짝)
		for ( int i = 0; i < dustX.length; i++ ) {   // 먼지를 하나씩
			int a = 90 + (int) ( 80 * Math.sin( frames * 0.05 + i ) );   // 반짝이는 밝기 (먼지마다 시점이 다름)
			g.setColor( new Color( 255, 190, 90, Math.max( 0, a ) ) );   // 주황 불빛 색 (밝기가 음수가 되지 않게)
			g.fillOval( (int) dustX[ i ], (int) dustY[ i ], 4, 4 );   // 4x4 동그라미
		}

		// 5) "아무 버튼을 눌러 영업 시작" : 네온이 다 켜진 뒤에 나타나서 스르륵 깜빡인다
		if ( !asking && frames >= LIGHT_ON ) {   // 선택지가 없고 네온이 다 켜졌으면
			// 0 -> 1 -> 0 으로 천천히 변하는 투명도
			float alpha = (float) ( ( Math.sin( ( frames - LIGHT_ON ) * 0.06 - Math.PI / 2 ) + 1 ) / 2 );
			g.setComposite( AlphaComposite.getInstance( AlphaComposite.SRC_OVER, alpha ) );   // 투명도 적용
			UI.center( g, "아무 버튼을 눌러 영업 시작", W / 2, 668, 30, Color.WHITE );   // 안내 글
			g.setComposite( old );   // 투명도 원래대로
		}

		UI.text( g, "ESC : 게임 종료", 20, H - 16, 16, new Color( 200, 190, 200 ) );   // 왼쪽 아래 안내 글

		if ( asking )   // 선택지가 떠 있으면
			choice.draw( g, mouse );   // 선택지 창 그리기
	}

	// ------------------------------------------------------------------
	//  처음 한 번만 : 벽돌 띠, 주황 빛줄기 그림 만들기
	// ------------------------------------------------------------------
	private void prepare()   // 무거운 그림을 처음 한 번만 만드는 메소드
	{
		// 벽돌 그림을 화면 높이(720)에 맞게 줄이고, 오른쪽에 좌우로 뒤집은 그림을 붙인다
		// -> 띠의 끝과 시작이 똑같이 맞물려서 이음새 없이 반복된다
		BufferedImage brick = UI.image( "title/brick.png" );   // 벽돌 그림
		int bw = brick.getWidth() * H / brick.getHeight();   // 높이를 720 에 맞췄을 때의 폭
		wall = new BufferedImage( bw * 2, H, BufferedImage.TYPE_INT_RGB );   // 그 폭의 2배짜리 빈 그림 (띠)
		Graphics2D g = wall.createGraphics();   // 띠에 그릴 붓
		// 줄일 때 부드럽게
		g.setRenderingHint( RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR );
		g.drawImage( brick, 0, 0, bw, H, null );   // 왼쪽 절반 : 벽돌 그림
		g.drawImage( brick, bw * 2, 0, -bw, H, null );     // 너비를 음수로 주면 좌우가 뒤집혀 그려진다
		g.dispose();   // 붓 정리

		// 주황 빛 : 오른쪽 위에서 퍼지는 은은한 빛 + 왼쪽 아래로 내려오는 빛줄기 3개
		light = new BufferedImage( W, H, BufferedImage.TYPE_INT_ARGB );   // 화면 크기의 투명한 빈 그림
		g = light.createGraphics();   // 그 그림에 그릴 붓
		g.setRenderingHint( RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON );   // 가장자리 부드럽게
		// 오른쪽 위에서 퍼지는 둥근 그라데이션 (주황 -> 투명)
		g.setPaint( new RadialGradientPaint( new Point( W - 40, -60 ), 950,
		            // 그라데이션 색 지정
		            new float[] { 0f, 1f }, new Color[] { new Color( 255, 160, 60, 120 ), new Color( 255, 140, 40, 0 ) } ) );
		g.fillRect( 0, 0, W, H );   // 화면 전체에 칠함
		int[] beamX = { 1180, 1000, 840 };                    // 빛줄기가 시작되는 위쪽 x
		int[] beamW = { 120, 70, 50 };                        // 빛줄기 굵기
		for ( int b = 0; b < beamX.length; b++ ) {   // 빛줄기를 하나씩
			// 가장자리가 부드럽게 보이도록 굵기를 조금씩 늘리며 아주 옅게 여러 번 겹쳐 칠한다
			for ( int layer = 0; layer < 6; layer++ ) {
				int w = beamW[ b ] + layer * 18;   // 겹마다 18픽셀씩 굵게
				int x0 = beamX[ b ] - w / 2;   // 왼쪽 위 시작 x
				// 위에서 왼쪽 아래로 비스듬히 내려가는 빛줄기 모양
				Polygon beam = new Polygon( new int[] { x0, x0 + w, x0 + w - 700, x0 - 700 }, new int[] { -20, -20, H + 20, H + 20 }, 4 );
				// 위는 옅은 주황, 아래로 갈수록 투명
				g.setPaint( new GradientPaint( beamX[ b ], 0, new Color( 255, 175, 70, 16 ), beamX[ b ] - 500, H, new Color( 255, 150, 50, 0 ) ) );
				g.fillPolygon( beam );   // 빛줄기 칠하기
			}
		}
		g.dispose();   // 붓 정리

		// [최적화] 화면에 빨리 그려지는 형식으로 바꿔 둔다 (UI.image 가 그림 파일에 해 주는 것과 같은 처리)
		wall = UI.toCompatible( wall );   // 벽돌 띠를 화면 형식으로 변환
		light = UI.toCompatible( light );   // 빛 그림을 화면 형식으로 변환
	}
}
