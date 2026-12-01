package cocktailbar;

import java.awt.*;

// ===================================================================
//  엔딩 화면
// ===================================================================
//  엔딩 A : 10억을 모았다 -> 부자 엔딩 (주인공이 대사창에서 말한다)
//  엔딩 B : 70일차 안에 서하의 호감도 100 -> 결혼 엔딩
//  엔딩 C : 결산 뒤 돈이 마이너스 -> 파산 엔딩
//  대사가 끝나면 엔딩 제목이 뜨고, 한 번 더 누르면 저장을 지우고 시작 화면으로.
//  대사 앞 "나|" 는 이름 입력에서 정한 주인공 이름으로 표시된다.
public class EndingPanel extends ViewPanel
{
	public static final char RICH = 'A', MARRY = 'B', BANKRUPT = 'C';

	private static final String[] ENDING_A = {
		"나|…통장에 찍힌 숫자를 몇 번이고 다시 세어 봤다.",
		"나|일, 십, 백, 천, 만… 10억.",
		"나|10억을 벌다니… 꿈을 이루었어!",
		"나|작은 바 하나로 시작한 꿈이, 드디어 여기까지 왔다.",
		"|그날 밤, 가게의 불은 평소보다 조금 더 늦게 꺼졌다."
	};
	private static final String[] ENDING_B = {
		"|사랑이란 무엇인가.",
		"|비가 내리던 어느 밤, 문에 달린 종이 울렸다.",
		"서하|(딸랑) …저, 아직 영업하시나요?",
		"나|서하 씨? 우산은요… 또 비 맞고 온 거예요?",
		"서하|헤헤. 처음 만난 날도 이랬죠...",
		"서하|저… 오늘은 손님으로 온 게 아니에요.",
		"|사랑이란 무엇인가.",
		"|그녀가 커다란 캔버스 하나를 조심스럽게 내민다.",
		"서하|그때는 가게만 그렸는데… 이번엔 카운터 안에 당신을 그려 넣었어요.",
		"서하|그리고… 파리 가는 거, 취소했어요.",
		"나|네? 그렇게 가고 싶어 했잖아요.",
		"서하|짐을 싸다가 이 그림을 다시 꺼내 봤어요. 그런데 손이 멈추더라고요.",
		"서하|제가 제일 그리고 싶었던 건 먼 나라 풍경이 아니라, 여기 있는 당신이었어요.",
		"서하|기다려 준다고 했죠? …근데 1년은 너무 길어요. 제가 못 기다리겠더라고요.",
		"서하|이 가게에서, 당신 옆에서 계속 그림을 그리고 싶어요.",
		"나|…서하 씨. 사실 저도.., 준비한 게 있어요.",
		"나|(작은 반지 상자를 꺼낸다)",
		"서하|……!",
		"|그리고 봄. 작은 바에서, 둘만의 결혼식이 열렸다."
	};
	private static final String[] ENDING_C = {
		"나|…통장 잔고에 마이너스가 찍혔다.",
		"나|재료값, 공과금… 더는 버틸 수가 없어.",
		"|다음 날 아침, 가게 문에는 '임대 문의' 종이가 붙었다.",
		"나|언젠가… 다시 문을 열 수 있을까."
	};

	private char type = RICH;
	private String[] lines = ENDING_A;
	private int index;
	private boolean finished;              // 대사가 다 끝나고 엔딩 제목이 떠 있는가
	public boolean preview;                // 테스트 메뉴(` 키)로 본 엔딩이면 true -> 저장 기록을 지우지 않는다
	private int frames;
	private final DialogueBox dlg = new DialogueBox();

	// 결혼 엔딩 : 처음엔 검은 화면, 이 대사가 나오는 순간부터 결혼식 그림이 천천히 밝아진다
	private static final String REVEAL_LINE = "서하|……!";
	private int reveal;                    // 그림이 보이기 시작한 뒤 지난 프레임 (-1 = 아직 검은 화면)

	// 결혼 엔딩에서 흩날리는 꽃잎 30장 : x, y, 떨어지는 속도
	private static final Color PETAL_WHITE = new Color( 255, 240, 250, 220 ), PETAL_PINK = new Color( 240, 130, 180, 220 );
	private final double[] petalX = new double[ 30 ], petalY = new double[ 30 ], petalSpeed = new double[ 30 ];

	public EndingPanel( Game game )
	{
		super( game );
	}

	public void setEnding( char type )
	{
		preview = false;
		this.type = type;
		lines = type == RICH ? ENDING_A : type == MARRY ? ENDING_B : ENDING_C;
		index = 0;
		finished = false;
		frames = 0;
		dlg.sayLine( lines[ 0 ] );
		// 결혼 엔딩에 그 대사가 있으면 검은 화면으로 시작, 아니면 처음부터 그림을 보여 준다
		reveal = ( type == MARRY && java.util.Arrays.asList( lines ).contains( REVEAL_LINE ) ) ? -1 : 999;
		for ( int i = 0; i < petalX.length; i++ ) {      // 꽃잎을 화면 여기저기에 흩어 놓는다
			petalX[ i ] = Math.random() * W;
			petalY[ i ] = Math.random() * H;
			petalSpeed[ i ] = 0.8 + Math.random() * 1.2;
		}
	}

	@Override
	public void update()
	{
		frames++;
		dlg.update();
		if ( reveal >= 0 ) reveal++;
		if ( type == MARRY && reveal >= 0 ) {
			// 꽃잎 : 아래로 떨어지면서 왼쪽으로 흩날린다. 화면 밖으로 나가면 위에서 다시
			for ( int i = 0; i < petalX.length; i++ ) {
				petalY[ i ] += petalSpeed[ i ];
				petalX[ i ] -= 0.6 + Math.sin( ( frames + i * 20 ) * 0.04 ) * 1.2;
				if ( petalY[ i ] > H || petalX[ i ] < -20 ) {
					petalX[ i ] = Math.random() * ( W + 300 );
					petalY[ i ] = -20;
				}
			}
		}
	}

	@Override
	public void onClick( Point p )
	{
		if ( frames < 30 ) return;
		if ( finished ) {
			if ( !preview ) GameData.deleteSave();   // 진짜 엔딩을 봤으니 저장 기록은 지운다
			game.backToTitle();
			return;
		}
		if ( !dlg.isDone() ) { dlg.finish(); return; }
		index++;
		if ( index < lines.length ) {
			dlg.sayLine( lines[ index ] );
			if ( reveal < 0 && lines[ index ].equals( REVEAL_LINE ) ) reveal = 0;   // 이제 그림을 보여 준다
		}
		else { finished = true; frames = 30; }
	}

	@Override
	protected void draw( Graphics2D g )
	{
		// [이미지] texture/background/ending_a.png  (사용자가 준 그림 : 부자 엔딩)
		// [이미지] texture/background/ending_b.png  (사용자가 준 그림 : 결혼 엔딩)
		// [이미지] texture/background/ending_c.png  (사용자가 준 그림 : 파산 엔딩)
		String bg = type == RICH ? "background/ending_a.png" : type == MARRY ? "background/ending_b.png" : "background/ending_c.png";
		g.setColor( Color.BLACK );
		g.fillRect( 0, 0, W, H );
		if ( reveal >= 0 ) {
			// 약 1.5초 동안 검은 화면에서 그림이 서서히 밝아진다
			Composite before = g.getComposite();
			g.setComposite( AlphaComposite.getInstance( AlphaComposite.SRC_OVER, Math.min( 1f, reveal / 90f ) ) );
			g.drawImage( UI.image( bg ), 0, 0, W, H, null );
			g.setComposite( before );
		}

		if ( type == MARRY && reveal >= 0 ) {
			// 흩날리는 분홍 꽃잎 (그림 없이 타원으로, 살짝 기울어 보이게 가로세로를 다르게)
			for ( int i = 0; i < petalX.length; i++ ) {
				int w = 10 + i % 3 * 4, h = 6 + i % 2 * 4;
				g.setColor( i % 3 == 0 ? PETAL_WHITE : PETAL_PINK );
				g.fillOval( (int) petalX[ i ], (int) petalY[ i ], w, h );
			}
		}

		if ( !finished ) {
			dlg.draw( g );
			return;
		}

		// 엔딩 제목
		float alpha = Math.min( 1f, ( frames - 30 ) / 60f );
		Composite old = g.getComposite();
		g.setComposite( AlphaComposite.getInstance( AlphaComposite.SRC_OVER, Math.max( 0f, alpha ) ) );
		g.setColor( new Color( 0, 0, 0, 200 ) );
		g.fillRect( 0, 240, W, 220 );
		UI.center( g, "ENDING " + type, W / 2, 320, 40, UI.CREAM );
		String title = type == RICH ? "부자가 된 바텐더" : type == MARRY ? "aftertaste." : "파산한 바텐더";
		UI.center( g, title, W / 2, 400, 64, type == BANKRUPT ? new Color( 190, 190, 200 ) : UI.GOLD );
		g.setComposite( old );
		if ( ( frames / 30 ) % 2 == 0 )
			UI.center( g, "클릭하면 처음 화면으로", W / 2, 520, 22, Color.WHITE );
	}
}
