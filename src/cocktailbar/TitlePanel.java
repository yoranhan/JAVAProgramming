package cocktailbar;

import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;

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
public class TitlePanel extends ViewPanel
{
	// [이미지] texture/title/*.png  (사용자가 준 그림)
	//  sign_on / sign_off : AFTER TASTE 글씨 (켜짐 / 꺼짐)
	//  glass_on / glass_half / glass_off : 칵테일 잔 (다 켜짐 / 잔만 켜짐 / 꺼짐)
	//  brick : 벽돌 벽
	private static final String SIGN_ON = "title/sign_on.png", SIGN_OFF = "title/sign_off.png";
	private static final String GLASS_ON = "title/glass_on.png", GLASS_HALF = "title/glass_half.png", GLASS_OFF = "title/glass_off.png";

	private static final int LIGHT_ON = 100;       // 이 프레임부터 네온이 계속 켜져 있다 (약 1.7초)
	private static final int GLASS_SWAP = 45;      // 잔 그림이 바뀌는 간격 (프레임)
	private static final double WALL_SPEED = 0.4;  // 벽이 흐르는 속도 (프레임당 픽셀)

	private int frames;
	private boolean asking;                       // 이어하기 선택지를 띄웠는가
	private final ChoiceBox choice = new ChoiceBox();

	private BufferedImage wall;                   // 벽돌 + 좌우 뒤집은 벽돌을 이어 붙인 띠 (이음새 없이 반복)
	private BufferedImage light;                  // 주황 빛줄기 (미리 그려 둔 한 장)

	// 떠다니는 불빛 먼지 14개 : x, y, 속도
	private final double[] dustX = new double[ 14 ], dustY = new double[ 14 ], dustSpeed = new double[ 14 ];

	public TitlePanel( Game game )
	{
		super( game );
		for ( int i = 0; i < dustX.length; i++ ) {
			dustX[ i ] = Math.random() * W;
			dustY[ i ] = Math.random() * H;
			dustSpeed[ i ] = 0.2 + Math.random() * 0.4;
		}
	}

	@Override public void onShow() { asking = false; frames = 0; }

	@Override
	public void update()
	{
		frames++;
		// 불빛 먼지 : 왼쪽 아래로 천천히 내려오다가 화면 밖으로 나가면 위에서 다시
		for ( int i = 0; i < dustX.length; i++ ) {
			dustX[ i ] -= dustSpeed[ i ] * 0.6;
			dustY[ i ] += dustSpeed[ i ];
			if ( dustY[ i ] > H || dustX[ i ] < 0 ) {
				dustX[ i ] = 300 + Math.random() * ( W - 300 );
				dustY[ i ] = -10;
			}
		}
	}

	@Override
	public void onKey( KeyEvent e )
	{
		if ( !asking ) pressAnything();
	}

	@Override
	public void onClick( Point p )
	{
		if ( !asking ) {
			pressAnything();
			return;
		}
		int i = choice.hit( p );
		if ( i == 0 ) game.continueGame();
		else if ( i == 1 ) game.newGame();
	}

	private void pressAnything()
	{
		if ( frames < LIGHT_ON ) {                // 네온이 켜지는 중에 누르면 바로 켜진 상태로
			frames = LIGHT_ON;
			return;
		}
		if ( GameData.hasSave() ) {
			asking = true;
			choice.set( "영업 준비",
			            new String[] { "이어하기  (" + GameData.savedDay() + "일차부터)", "처음부터 시작" },
			            new String[] { "저장된 가게로 돌아갑니다", "저장 기록을 지우고 새로 시작합니다" } );
		} else {
			game.newGame();
		}
	}

	// 네온이 켜져 있는가 : 꺼짐 -> 3번 깜빡 -> 계속 켜짐
	private boolean neonLit()
	{
		return frames >= LIGHT_ON
		    || ( frames >= 40 && frames < 46 )    // 깜빡 1
		    || ( frames >= 58 && frames < 63 )    // 깜빡 2
		    || ( frames >= 76 && frames < 86 );   // 깜빡 3
	}

	@Override
	protected void draw( Graphics2D g )
	{
		if ( wall == null ) prepare();

		// 1) 벽돌 벽 : 띠를 왼쪽으로 밀면서 두 번 그려 끝없이 이어지게
		int offset = (int) ( frames * WALL_SPEED ) % wall.getWidth();
		g.drawImage( wall, -offset, 0, null );
		g.drawImage( wall, wall.getWidth() - offset, 0, null );

		// 2) 주황 빛 : 투명도만 천천히 오르내린다 (잔잔하게 숨 쉬는 느낌)
		float glow = (float) ( 0.8 + 0.2 * Math.sin( frames * 0.02 ) );
		Composite old = g.getComposite();
		g.setComposite( AlphaComposite.getInstance( AlphaComposite.SRC_OVER, glow ) );
		g.drawImage( light, 0, 0, null );
		g.setComposite( old );

		// 3) 네온 전광판
		if ( neonLit() ) {
			g.drawImage( UI.image( SIGN_ON ), 0, 0, null );
			boolean full = ( ( frames - LIGHT_ON ) / GLASS_SWAP ) % 2 == 0 || frames < LIGHT_ON;
			g.drawImage( UI.image( full ? GLASS_ON : GLASS_HALF ), 0, 0, null );   // 다 켜짐 -> 잔만 -> 다 켜짐 ...
		} else {
			g.drawImage( UI.image( SIGN_OFF ), 0, 0, null );
			g.drawImage( UI.image( GLASS_OFF ), 0, 0, null );
		}

		// 4) 불빛 먼지 (반짝반짝)
		for ( int i = 0; i < dustX.length; i++ ) {
			int a = 90 + (int) ( 80 * Math.sin( frames * 0.05 + i ) );
			g.setColor( new Color( 255, 190, 90, Math.max( 0, a ) ) );
			g.fillOval( (int) dustX[ i ], (int) dustY[ i ], 4, 4 );
		}

		// 5) "아무 버튼을 눌러 영업 시작" : 네온이 다 켜진 뒤에 나타나서 스르륵 깜빡인다
		if ( !asking && frames >= LIGHT_ON ) {
			float alpha = (float) ( ( Math.sin( ( frames - LIGHT_ON ) * 0.06 - Math.PI / 2 ) + 1 ) / 2 );
			g.setComposite( AlphaComposite.getInstance( AlphaComposite.SRC_OVER, alpha ) );
			UI.center( g, "아무 버튼을 눌러 영업 시작", W / 2, 668, 30, Color.WHITE );
			g.setComposite( old );
		}

		UI.text( g, "ESC : 게임 종료", 20, H - 16, 16, new Color( 200, 190, 200 ) );

		if ( asking )
			choice.draw( g, mouse );
	}

	// ------------------------------------------------------------------
	//  처음 한 번만 : 벽돌 띠, 주황 빛줄기 그림 만들기
	// ------------------------------------------------------------------
	private void prepare()
	{
		// 벽돌 그림을 화면 높이(720)에 맞게 줄이고, 오른쪽에 좌우로 뒤집은 그림을 붙인다
		// -> 띠의 끝과 시작이 똑같이 맞물려서 이음새 없이 반복된다
		BufferedImage brick = UI.image( "title/brick.png" );
		int bw = brick.getWidth() * H / brick.getHeight();
		wall = new BufferedImage( bw * 2, H, BufferedImage.TYPE_INT_RGB );
		Graphics2D g = wall.createGraphics();
		g.setRenderingHint( RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR );
		g.drawImage( brick, 0, 0, bw, H, null );
		g.drawImage( brick, bw * 2, 0, -bw, H, null );     // 너비를 음수로 주면 좌우가 뒤집혀 그려진다
		g.dispose();

		// 주황 빛 : 오른쪽 위에서 퍼지는 은은한 빛 + 왼쪽 아래로 내려오는 빛줄기 3개
		light = new BufferedImage( W, H, BufferedImage.TYPE_INT_ARGB );
		g = light.createGraphics();
		g.setRenderingHint( RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON );
		g.setPaint( new RadialGradientPaint( new Point( W - 40, -60 ), 950,
		            new float[] { 0f, 1f }, new Color[] { new Color( 255, 160, 60, 120 ), new Color( 255, 140, 40, 0 ) } ) );
		g.fillRect( 0, 0, W, H );
		int[] beamX = { 1180, 1000, 840 };                    // 빛줄기가 시작되는 위쪽 x
		int[] beamW = { 120, 70, 50 };                        // 빛줄기 굵기
		for ( int b = 0; b < beamX.length; b++ ) {
			// 가장자리가 부드럽게 보이도록 굵기를 조금씩 늘리며 아주 옅게 여러 번 겹쳐 칠한다
			for ( int layer = 0; layer < 6; layer++ ) {
				int w = beamW[ b ] + layer * 18;
				int x0 = beamX[ b ] - w / 2;
				Polygon beam = new Polygon( new int[] { x0, x0 + w, x0 + w - 700, x0 - 700 }, new int[] { -20, -20, H + 20, H + 20 }, 4 );
				g.setPaint( new GradientPaint( beamX[ b ], 0, new Color( 255, 175, 70, 16 ), beamX[ b ] - 500, H, new Color( 255, 150, 50, 0 ) ) );
				g.fillPolygon( beam );
			}
		}
		g.dispose();

		// [최적화] 화면에 빨리 그려지는 형식으로 바꿔 둔다 (UI.image 가 그림 파일에 해 주는 것과 같은 처리)
		wall = UI.toCompatible( wall );
		light = UI.toCompatible( light );
	}
}
