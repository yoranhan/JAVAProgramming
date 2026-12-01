package cocktailbar;   // 이 파일이 cocktailbar 패키지에 속한다는 선언

import java.awt.*;   // Graphics2D, Color, Composite 같은 AWT 클래스

// ===================================================================
//  엔딩 화면
// ===================================================================
//  엔딩 A : 10억을 모았다 -> 부자 엔딩 (주인공이 대사창에서 말한다)
//  엔딩 B : 70일차 안에 서하의 호감도 100 -> 결혼 엔딩
//  엔딩 C : 결산 뒤 돈이 마이너스 -> 파산 엔딩
//  대사가 끝나면 엔딩 제목이 뜨고, 한 번 더 누르면 저장을 지우고 시작 화면으로.
//  대사 앞 "나|" 는 이름 입력에서 정한 주인공 이름으로 표시된다.
public class EndingPanel extends ViewPanel   // 엔딩 화면. ViewPanel 을 상속함
{
	public static final char RICH = 'A', MARRY = 'B', BANKRUPT = 'C';   // 엔딩 종류 : A 부자, B 결혼, C 파산

	private static final String[] ENDING_A = {   // 엔딩 A (부자) 대사
		"나|…통장에 찍힌 숫자를 몇 번이고 다시 세어 봤다.",
		"나|일, 십, 백, 천, 만… 10억.",
		"나|10억을 벌다니… 꿈을 이루었어!",
		"나|작은 바 하나로 시작한 꿈이, 드디어 여기까지 왔다.",
		"|그날 밤, 가게의 불은 평소보다 조금 더 늦게 꺼졌다."
	};
	private static final String[] ENDING_B = {   // 엔딩 B (결혼) 대사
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
	private static final String[] ENDING_C = {   // 엔딩 C (파산) 대사
		"나|…통장 잔고에 마이너스가 찍혔다.",
		"나|재료값, 공과금… 더는 버틸 수가 없어.",
		"|다음 날 아침, 가게 문에는 '임대 문의' 종이가 붙었다.",
		"나|언젠가… 다시 문을 열 수 있을까."
	};

	private char type = RICH;   // 지금 엔딩 종류
	private String[] lines = ENDING_A;   // 지금 엔딩의 대사 배열
	private int index;   // 지금 몇 번째 대사인지
	private boolean finished;              // 대사가 다 끝나고 엔딩 제목이 떠 있는가
	public boolean preview;                // 테스트 메뉴(` 키)로 본 엔딩이면 true -> 저장 기록을 지우지 않는다
	private int frames;   // 화면이 보인 뒤 지난 프레임
	private final DialogueBox dlg = new DialogueBox();   // 대화창

	// 결혼 엔딩 : 처음엔 검은 화면, 이 대사가 나오는 순간부터 결혼식 그림이 천천히 밝아진다
	private static final String REVEAL_LINE = "서하|……!";   // 이 대사가 나올 때 배경이 보이기 시작함
	private int reveal;                    // 그림이 보이기 시작한 뒤 지난 프레임 (-1 = 아직 검은 화면)

	// 결혼 엔딩에서 흩날리는 꽃잎 30장 : x, y, 떨어지는 속도
	// 꽃잎 색 (흰색, 분홍)
	private static final Color PETAL_WHITE = new Color( 255, 240, 250, 220 ), PETAL_PINK = new Color( 240, 130, 180, 220 );
	// 꽃잎 30개의 x, y, 떨어지는 속도
	private final double[] petalX = new double[ 30 ], petalY = new double[ 30 ], petalSpeed = new double[ 30 ];

	public EndingPanel( Game game )   // 생성자
	{
		super( game );   // 부모(ViewPanel) 생성자
	}

	public void setEnding( char type )   // 어떤 엔딩을 보여 줄지 정하는 메소드 (Game 이 부름)
	{
		preview = false;   // 일단 미리보기 아님 (Game.previewEnding 이 뒤에서 true 로 바꿈)
		this.type = type;   // 엔딩 종류 저장
		lines = type == RICH ? ENDING_A : type == MARRY ? ENDING_B : ENDING_C;   // 종류에 맞는 대사 배열 고르기
		index = 0;   // 첫 대사부터
		finished = false;   // 아직 안 끝남
		frames = 0;   // 시계 초기화
		dlg.sayLine( lines[ 0 ] );   // 첫 대사 보여 주기
		// 결혼 엔딩에 그 대사가 있으면 검은 화면으로 시작, 아니면 처음부터 그림을 보여 준다
		// 결혼 엔딩이면 검은 화면(-1)으로 시작, 나머지는 처음부터 보임(999)
		reveal = ( type == MARRY && java.util.Arrays.asList( lines ).contains( REVEAL_LINE ) ) ? -1 : 999;
		for ( int i = 0; i < petalX.length; i++ ) {      // 꽃잎을 화면 여기저기에 흩어 놓는다
			petalX[ i ] = Math.random() * W;   // 화면 안 무작위 x
			petalY[ i ] = Math.random() * H;   // 화면 안 무작위 y
			petalSpeed[ i ] = 0.8 + Math.random() * 1.2;   // 0.8 ~ 2.0 사이 속도
		}
	}

	@Override
	public void update()   // 매 프레임
	{
		frames++;   // 시계 증가
		dlg.update();   // 대사 글자 한 글자씩
		if ( reveal >= 0 ) reveal++;   // 배경이 보이기 시작했으면 시간 증가
		if ( type == MARRY && reveal >= 0 ) {   // 결혼 엔딩이고 배경이 보이면 꽃잎을 날림
			// 꽃잎 : 아래로 떨어지면서 왼쪽으로 흩날린다. 화면 밖으로 나가면 위에서 다시
			for ( int i = 0; i < petalX.length; i++ ) {   // 꽃잎을 하나씩
				petalY[ i ] += petalSpeed[ i ];   // 아래로
				// 왼쪽으로 하늘하늘 (sin 으로 좌우로 흔들림)
				petalX[ i ] -= 0.6 + Math.sin( ( frames + i * 20 ) * 0.04 ) * 1.2;
				if ( petalY[ i ] > H || petalX[ i ] < -20 ) {   // 화면 밖으로 나가면
					petalX[ i ] = Math.random() * ( W + 300 );   // 오른쪽 위 아무 데서나
					petalY[ i ] = -20;   // 화면 위 밖에서 다시 시작
				}
			}
		}
	}

	@Override
	public void onClick( Point p )   // 클릭 처리
	{
		if ( frames < 30 ) return;   // 화면이 뜬 직후 0.5초 동안은 클릭 무시 (실수로 넘기지 않게)
		if ( finished ) {   // 엔딩 제목까지 다 나왔으면
			if ( !preview ) GameData.deleteSave();   // 진짜 엔딩을 봤으니 저장 기록은 지운다
			game.backToTitle();   // 시작 화면으로
			return;   // 끝
		}
		if ( !dlg.isDone() ) { dlg.finish(); return; }   // 대사가 아직 나오는 중이면 바로 끝까지 보여 줌
		index++;   // 다음 대사로
		if ( index < lines.length ) {   // 대사가 남았으면
			dlg.sayLine( lines[ index ] );   // 다음 대사 보여 주기
			if ( reveal < 0 && lines[ index ].equals( REVEAL_LINE ) ) reveal = 0;   // 이제 그림을 보여 준다
		}
		else { finished = true; frames = 30; }   // 대사가 끝났으면 엔딩 제목 단계로 (시계를 30 으로 맞춰 서서히 나타나게)
	}

	@Override
	protected void draw( Graphics2D g )   // 화면 그리기
	{
		// [이미지] texture/background/ending_a.png  (사용자가 준 그림 : 부자 엔딩)
		// [이미지] texture/background/ending_b.png  (사용자가 준 그림 : 결혼 엔딩)
		// [이미지] texture/background/ending_c.png  (사용자가 준 그림 : 파산 엔딩)
		// 엔딩 종류에 맞는 배경 그림
		String bg = type == RICH ? "background/ending_a.png" : type == MARRY ? "background/ending_b.png" : "background/ending_c.png";
		g.setColor( Color.BLACK );   // 검은색
		g.fillRect( 0, 0, W, H );   // 화면 전체를 검게
		if ( reveal >= 0 ) {   // 배경이 보일 차례면
			// 약 1.5초 동안 검은 화면에서 그림이 서서히 밝아진다
			Composite before = g.getComposite();   // 원래 투명도 기억
			// 90프레임(1.5초)에 걸쳐 서서히 나타남
			g.setComposite( AlphaComposite.getInstance( AlphaComposite.SRC_OVER, Math.min( 1f, reveal / 90f ) ) );
			g.drawImage( UI.image( bg ), 0, 0, W, H, null );   // 배경 그림
			g.setComposite( before );   // 투명도 원래대로
		}

		if ( type == MARRY && reveal >= 0 ) {   // 결혼 엔딩이고 배경이 보이면
			// 흩날리는 분홍 꽃잎 (그림 없이 타원으로, 살짝 기울어 보이게 가로세로를 다르게)
			for ( int i = 0; i < petalX.length; i++ ) {   // 꽃잎을 하나씩
				int w = 10 + i % 3 * 4, h = 6 + i % 2 * 4;   // 꽃잎마다 조금씩 다른 크기
				g.setColor( i % 3 == 0 ? PETAL_WHITE : PETAL_PINK );   // 3개 중 1개는 흰색, 나머지는 분홍
				g.fillOval( (int) petalX[ i ], (int) petalY[ i ], w, h );   // 타원으로 꽃잎 그리기
			}
		}

		if ( !finished ) {   // 대사가 아직 남았으면
			dlg.draw( g );   // 대화창 그리기
			return;   // 제목은 아직 그리지 않음
		}

		// 엔딩 제목
		float alpha = Math.min( 1f, ( frames - 30 ) / 60f );   // 1초에 걸쳐 서서히 나타나는 투명도
		Composite old = g.getComposite();   // 원래 투명도 기억
		// 투명도 적용 (음수가 되지 않게)
		g.setComposite( AlphaComposite.getInstance( AlphaComposite.SRC_OVER, Math.max( 0f, alpha ) ) );
		g.setColor( new Color( 0, 0, 0, 200 ) );   // 반투명 검정
		g.fillRect( 0, 240, W, 220 );   // 가운데 띠
		UI.center( g, "ENDING " + type, W / 2, 320, 40, UI.CREAM );   // "ENDING A" 같은 글
		String title = type == RICH ? "부자가 된 바텐더" : type == MARRY ? "aftertaste." : "파산한 바텐더";   // 엔딩 제목
		// 파산은 회색, 나머지는 금색
		UI.center( g, title, W / 2, 400, 64, type == BANKRUPT ? new Color( 190, 190, 200 ) : UI.GOLD );
		g.setComposite( old );   // 투명도 원래대로
		if ( ( frames / 30 ) % 2 == 0 )   // 30프레임마다 깜빡이며
			UI.center( g, "클릭하면 처음 화면으로", W / 2, 520, 22, Color.WHITE );   // 안내 글
	}
}
