package cocktailbar;   // 이 파일이 cocktailbar 패키지에 속한다는 선언

import java.awt.*;   // Rectangle, Color, Composite 같은 AWT 클래스
import java.awt.geom.AffineTransform;   // 그림을 옮기고 돌리는 변환 정보(AffineTransform)
import java.awt.image.BufferedImage;   // 그림 한 장
import java.util.ArrayList;   // 목록(ArrayList)
import java.util.EnumMap;   // 열거형 키 맵(EnumMap)
import java.util.Map;   // 맵 공통 타입(Map)

// ===================================================================
//  칵테일 만드는 화면  -  참고 그림 4번
// ===================================================================
//  배치 :  왼쪽 위/아래 = 진, 럼   오른쪽 위/아래 = 보드카, 데킬라   아래 가운데 = 위스키
//          가운데 = 셰이커,  맨 위 선반 = 부재료 17종
//  순서 :  ADDING  재료 클릭해서 넣기 (1번 클릭 = 1개)
//          SHAKING 셰이커 클릭 -> 뚜껑 닫고 흔드는 연출
//          GLASS   잔 5종 중 하나 고르기
//          POURING 잔에 따르는 연출
//          DONE    완성! [서빙하기] 또는 [다시 만들기]
//  ※ 제한 시간(보통 30초, 수상한 손님 10~30초)은 이 화면에 들어오는 순간부터 흐른다.
//  ※ 해금 안 된 기본 술 칸은 "술 해금 필요" 로 막혀 있다.
//  ※ [다시 만들기] / [비우기] 를 할 때마다 그날 공과금(수도세·전기세·부가세)이 늘어난다.
//  ※ 레시피에 없는 조합은 "알 수 없는 술" 이 되고 그림이 모자이크로 보인다.
public class MakePanel extends ViewPanel   // 칵테일 제조 화면. ViewPanel 을 상속함
{
	// 제조 단계 : 재료 넣기 / 흔들기 / 잔 고르기 / 따르기 / 완성
	private enum State { ADDING, SHAKING, GLASS, POURING, DONE }

	// 셰이커 위치 (그림 150x360, 원래 도트 30x72 를 5배)
	private static final int SHX = 565, SHY = 170, PX = 5;   // 셰이커 그림 위치(x, y)와 도트 한 칸 크기(5픽셀)
	private final Rectangle shakerRect = new Rectangle( SHX, SHY, 150, 360 );   // 셰이커 클릭 영역

	private final EnumMap<Ingredient, Rectangle> slots = new EnumMap<>( Ingredient.class );   // 재료 -> 선반 칸 위치
	private final Rectangle[] glassRects = new Rectangle[ 5 ];   // 잔 5개 선택 칸
	private final Rectangle memo      = new Rectangle( 810, 150, 240, 230 );   // 주문 메모 위치
	private final Rectangle contents  = new Rectangle( 240, 150, 230, 330 );   // 셰이커 속 재료 목록 위치
	private final Rectangle bookBtn   = new Rectangle( 810, 400, 240, 52 );   // 레시피 북 버튼
	private final Rectangle shakeBtn  = new Rectangle( 810, 466, 240, 52 );   // 흔들기 버튼
	private final Rectangle clearBtn  = new Rectangle( 250, 494, 210, 46 );   // 비우기 버튼
	private final Rectangle serveBtn  = new Rectangle( 520, 474, 240, 60 );   // 서빙 버튼
	private final Rectangle remakeBtn = new Rectangle( 520, 548, 240, 40 );   // 다시 만들기 버튼

	private Customer customer;   // 지금 주문한 손님
	private final Mix mix = new Mix();   // 셰이커 속 재료
	private Glass glass;   // 고른 잔
	private State state = State.ADDING;   // 지금 단계
	private int frames;   // 단계가 바뀐 뒤 지난 프레임
	private boolean bookOpen;           // 레시피 북을 펼쳤는가
	private String toast = "";   // 알림 글
	private int toastFrames;   // 알림이 남은 시간

	public MakePanel( Game game )   // 생성자
	{
		super( game );   // 부모(ViewPanel) 생성자

		// ---- 기본 술 5칸 (참고 그림 4번의 네모 5개) ----
		slots.put( Ingredient.GIN,     new Rectangle( 60,   140, 150, 214 ) );   // 진 칸 (왼쪽 위)
		slots.put( Ingredient.RUM,     new Rectangle( 60,   372, 150, 214 ) );   // 럼 칸 (왼쪽 아래)
		slots.put( Ingredient.VODKA,   new Rectangle( 1070, 140, 150, 214 ) );   // 보드카 칸 (오른쪽 위)
		slots.put( Ingredient.TEQUILA, new Rectangle( 1070, 372, 150, 214 ) );   // 데킬라 칸 (오른쪽 아래)
		slots.put( Ingredient.WHISKY,  new Rectangle( 500,  596, 280, 116 ) );   // 위스키 칸 (아래 가운데, 눕혀서 표시)

		// ---- 부재료 17칸 : 맨 위 선반에 한 줄로 ----
		ArrayList<Ingredient> mixers = Ingredient.mixers();   // 부재료 17종
		for ( int i = 0; i < mixers.size(); i++ )   // 하나씩
			slots.put( mixers.get( i ), new Rectangle( 45 + i * 70, 10, 66, 106 ) );   // 위쪽에 70픽셀 간격으로 한 줄로 배치

		// ---- 잔 고르기 카드 5장 ----
		for ( int i = 0; i < 5; i++ )   // 잔 5개를
			glassRects[ i ] = new Rectangle( 65 + i * 235, 230, 220, 270 );   // 가로로 235픽셀 간격으로 배치
	}

	// 바 화면에서 "만들러 가기" 를 누르면 불린다
	public void begin( Customer c )   // 제조 시작 (Game.openMake 가 부름)
	{
		customer = c;   // 손님 저장
		c.timeLeft = c.order.timeLimit;      // 제한 시간은 여기서부터 흐른다
		mix.clear();   // 셰이커 비우기
		glass = null;   // 잔 선택 초기화
		bookOpen = false;   // 레시피 북 닫기
		setState( State.ADDING );   // 재료 넣기 단계부터
	}

	// 시간 초과로 강제로 끝날 때
	public void abort()   // 제조 중단 (시간 초과 때 BarPanel 이 부름)
	{
		mix.clear();   // 셰이커 비우기
		bookOpen = false;   // 레시피 북 닫기
		setState( State.ADDING );   // 처음 단계로
	}

	private void setState( State s )   // 단계를 바꾸는 메소드
	{
		state = s;   // 단계 저장
		frames = 0;   // 단계 시간 초기화
	}

	private void showToast( String s )   // 알림 보여 주기
	{
		toast = s;   // 알림 글 저장
		toastFrames = 120;   // 120프레임(2초) 동안 보임
	}

	// ==================================================================
	//  입력
	// ==================================================================
	@Override
	public void onClick( Point p )   // 클릭 처리
	{
		if ( bookOpen ) {                     // 레시피 북은 아무 데나 누르면 닫힌다
			bookOpen = false;   // 레시피 북 닫기
			return;   // 이번 클릭은 여기까지
		}
		switch ( state ) {   // 지금 단계에 따라 나눔
			case ADDING:   // 재료 넣는 단계
				for ( Map.Entry<Ingredient, Rectangle> e : slots.entrySet() )   // 선반 칸을 하나씩
					if ( e.getValue().contains( p ) ) {   // 클릭한 칸이면
						if ( game.data().isUnlocked( e.getKey() ) ) addIngredient( e.getKey() );   // 해금된 재료면 넣기
						else showToast( e.getKey().name + " : 술 해금 필요!" );   // 잠긴 재료면 안내
						return;   // 끝
					}
				// 셰이커나 흔들기 버튼이면 흔들기 시작
				if ( shakerRect.contains( p ) || shakeBtn.contains( p ) ) startShake();
				else if ( clearBtn.contains( p ) && !mix.isEmpty() ) {   // 비우기 버튼이고 셰이커에 뭔가 있으면
					mix.clear();   // 셰이커 비우기
					game.data().todayRemakes++;   // 다시 만들기 횟수 +1 (공과금 증가)
					showToast( "셰이커 비움" );   // 알림
				}
				else if ( bookBtn.contains( p ) ) bookOpen = true;   // 레시피 북 버튼이면 펼치기
				break;   // switch 빠져나가기

			case GLASS:   // 잔 고르는 단계
				for ( int i = 0; i < glassRects.length; i++ )   // 잔 칸을 하나씩
					if ( glassRects[ i ].contains( p ) ) {   // 클릭한 칸이면
						glass = Glass.values()[ i ];   // 그 순서의 잔으로 정함
						setState( State.POURING );   // 따르기 단계로
					}
				break;   // switch 빠져나가기

			case DONE:   // 완성 단계
				if ( serveBtn.contains( p ) ) game.serve( mix, glass );   // 서빙 버튼이면 바 화면으로 술과 잔을 넘김
				else if ( remakeBtn.contains( p ) ) {   // 다시 만들기 버튼이면
					mix.clear();   // 셰이커 비우기
					game.data().todayRemakes++;          // 다시 만들기 횟수 -> 공과금 증가
					setState( State.ADDING );   // 처음 단계로
				}
				break;   // switch 빠져나가기

			default: break;   // 흔들기/따르기 중에는 클릭 무시
		}
	}

	private void addIngredient( Ingredient ing )   // 재료 하나 넣기
	{
		if ( mix.total() >= Mix.MAX ) {   // 이미 8개면
			showToast( "셰이커 최대치 도달!" );   // 안내
			return;   // 더 넣지 않음
		}
		try {   // 예외가 날 수 있는 부분
			game.data().useStock( ing );     // 재고가 없으면 여기서 예외가 던져진다
			mix.add( ing );   // 재고를 썼으면 셰이커에 추가
		} catch ( GameData.OutOfStockException e ) {   // 재고가 없다는 예외를 받으면
			showToast( e.getMessage() );   // 예외 메시지("○○ 재고가 없어요!")를 알림으로
		}
	}

	private void startShake()   // 흔들기 시작
	{
		if ( mix.isEmpty() ) {   // 셰이커가 비어 있으면
			showToast( "재료를 먼저 넣어 주세요!" );   // 안내
			return;   // 시작하지 않음
		}
		setState( State.SHAKING );   // 흔들기 단계로
	}

	@Override
	public void update()   // 매 프레임
	{
		game.bar.tickPatience();                // 칵테일을 만드는 동안 손님의 제한 시간이 흐른다
		frames++;   // 단계 시간 증가
		if ( toastFrames > 0 ) toastFrames--;   // 알림 시간 줄이기
		if ( state == State.SHAKING && frames >= 100 ) setState( State.GLASS );     // 약 1.7초 흔들기
		if ( state == State.POURING && frames >= 70 ) setState( State.DONE );       // 약 1.2초 따르기
	}

	// ==================================================================
	//  그리기
	// ==================================================================
	@Override
	protected void draw( Graphics2D g )   // 화면 그리기
	{
		// [이미지] texture/background/make.png  <- 작업대(제조 화면) 배경 사진 필요 (현재 임시)
		g.drawImage( UI.image( "background/make.png" ), 0, 0, W, H, null );   // 배경 그림

		drawSlots( g );   // 재료 선반
		drawContents( g );   // 셰이커 속 재료 목록
		drawMemo( g );   // 주문 메모

		boolean adding = state == State.ADDING;   // 재료 넣는 단계인지 (버튼을 누를 수 있는지)
		// 레시피 버튼 (북이 없으면 "레시피 메모")
		UI.button( g, bookBtn, game.data().recipeBook ? "레시피 북" : "레시피 메모", mouse, adding );
		UI.button( g, shakeBtn, "흔들기!", mouse, adding && !mix.isEmpty() );   // 흔들기 버튼 (재료가 있어야 눌림)
		UI.button( g, clearBtn, "비우기", mouse, adding && !mix.isEmpty() );   // 비우기 버튼 (재료가 있어야 눌림)

		switch ( state ) {   // 단계에 따라 가운데를 다르게 그림
			case ADDING:  drawShakerOpen( g ); break;   // 뚜껑 열린 셰이커 + 액체
			case SHAKING: drawShaking( g ); break;   // 흔드는 셰이커
			case GLASS:   drawShakerClosed( g, 0, 0, 0 ); drawGlassChoice( g ); break;   // 닫힌 셰이커 + 잔 고르기 창
			case POURING: drawPouring( g ); break;   // 잔에 따르기
			case DONE:    drawDone( g ); break;   // 완성된 술
		}

		if ( game.data().day <= 3 && adding )   // 3일차까지 재료 넣는 단계면
			UI.shadow( g, "재료 클릭 → shake! → 잔 고르기 → 서빙!", 240, 575, 18, UI.CREAM );   // 사용법 안내

		if ( bookOpen ) drawBook( g );   // 레시피 북이 펼쳐져 있으면 맨 위에 그림

		if ( toastFrames > 0 ) {   // 알림이 남아 있으면
			g.setColor( new Color( 0, 0, 0, 190 ) );   // 반투명 검정
			g.fillRect( 290, 124, 700, 44 );   // 알림 띠
			UI.center( g, toast, W / 2, 155, 22, UI.GOLD );   // 알림 글
		}
	}

	// 재료 칸들 (기본 술 5 + 부재료 17)
	private void drawSlots( Graphics2D g )   // 재료 선반을 그리는 메소드
	{
		GameData d = game.data();   // 게임 데이터
		for ( Map.Entry<Ingredient, Rectangle> e : slots.entrySet() ) {   // 선반 칸을 하나씩
			Ingredient ing = e.getKey();   // 재료
			Rectangle r = e.getValue();   // 칸 위치
			boolean hover = state == State.ADDING && r.contains( mouse );   // 재료 넣는 단계에서 마우스가 칸 위에 있는지
			int stock = d.stockOf( ing );   // 재고 개수

			// 칸 배경
			g.setColor( hover ? UI.GOLD : new Color( 20, 14, 16 ) );   // 마우스가 올라가면 금색 테두리
			g.fillRect( r.x - 3, r.y - 3, r.width + 6, r.height + 6 );   // 테두리 칠하기
			g.setColor( new Color( 52, 38, 34, 235 ) );   // 칸 배경색
			g.fillRect( r.x, r.y, r.width, r.height );   // 칸 칠하기

			// [이미지] texture/bottle/*.png , texture/mixer/*.png  (Ingredient.java 참고)
			BufferedImage img = UI.image( ing.image );   // 재료 그림
			Composite old = g.getComposite();   // 원래 투명도 기억
			// 재고가 없으면 흐리게
			if ( stock <= 0 ) g.setComposite( AlphaComposite.getInstance( AlphaComposite.SRC_OVER, 0.3f ) );

			if ( ing == Ingredient.WHISKY ) {   // 위스키면 눕혀서 그림
				// 아래 가운데 칸은 가로로 넓어서 병을 눕혀서 그린다
				AffineTransform at = g.getTransform();   // 원래 변환 기억
				g.translate( r.x + 95, r.y + r.height / 2 );   // 그림 중심으로 원점 옮기기
				g.rotate( -Math.PI / 2 );   // -90도 회전
				g.drawImage( img, -img.getWidth() / 2, -img.getHeight() / 2, null );   // 중심 기준으로 그림
				g.setTransform( at );   // 변환 원래대로
				g.setComposite( old );   // 투명도 원래대로
				UI.shadow( g, ing.name, r.x + 175, r.y + 50, 24, Color.WHITE );   // 이름
				// 재고 (없으면 빨간색)
				UI.shadow( g, "재고 " + stock, r.x + 175, r.y + 84, 18, stock > 0 ? UI.CREAM : UI.RED );
			} else if ( ing.base ) {   // 나머지 기본 술이면
				g.drawImage( img, r.x + ( r.width - img.getWidth() ) / 2, r.y + 8, null );   // 칸 가로 가운데에 병 그림
				g.setComposite( old );   // 투명도 원래대로
				UI.shadow( g, ing.name, r.x + 12, r.y + r.height - 14, 22, Color.WHITE );   // 이름
				// 재고 (없으면 빨간색)
				UI.shadow( g, "×" + stock, r.x + r.width - 52, r.y + r.height - 14, 18, stock > 0 ? UI.CREAM : UI.RED );
			} else {   // 부재료면
				g.drawImage( img, r.x + ( r.width - img.getWidth() ) / 2, r.y + 2, null );   // 칸 가로 가운데에 그림
				g.setComposite( old );   // 투명도 원래대로
				g.setFont( UI.font( 13 ) );   // 작은 글꼴
				int w = g.getFontMetrics().stringWidth( ing.name );   // 이름 폭
				UI.shadow( g, ing.name, r.x + ( r.width - w ) / 2, r.y + 94, 13, Color.WHITE );   // 이름을 칸 가운데 아래에
				UI.shadow( g, "" + stock, r.x + 4, r.y + 16, 13, stock > 0 ? UI.CREAM : UI.RED );   // 재고를 왼쪽 위에
			}

			// 해금 안 된 기본 술 : 어둡게 덮고 "술 해금 필요"
			if ( !d.isUnlocked( ing ) ) {   // 잠긴 재료면
				g.setColor( new Color( 0, 0, 0, 190 ) );   // 반투명 검정
				g.fillRect( r.x, r.y, r.width, r.height );   // 칸을 덮음
				UI.center( g, "술 해금", r.x + r.width / 2, r.y + r.height / 2 - 4, 22, UI.GOLD );   // "술 해금"
				UI.center( g, "필요", r.x + r.width / 2, r.y + r.height / 2 + 24, 22, UI.GOLD );   // "필요"
			}
		}
	}

	// 셰이커에 들어간 재료 목록
	private void drawContents( Graphics2D g )   // 셰이커 속 재료 목록을 그리는 메소드
	{
		UI.box( g, contents );   // 상자
		UI.text( g, "셰이커 속 재료", contents.x + 16, contents.y + 34, 20, UI.GOLD );   // 제목
		UI.text( g, mix.total() + " / " + Mix.MAX, contents.x + 170, contents.y + 34, 16, UI.CREAM );   // "3 / 8" 개수
		int y = contents.y + 72;   // 첫 줄 y
		if ( mix.isEmpty() )   // 비어 있으면
			UI.text( g, "(비어 있음)", contents.x + 16, y, 18, new Color( 160, 150, 150 ) );   // "(비어 있음)"
		for ( Map.Entry<Ingredient, Integer> e : mix.parts().entrySet() ) {   // 재료와 개수를 하나씩
			g.setColor( e.getKey().color );   // 재료 색
			g.fillRect( contents.x + 16, y - 15, 14, 14 );   // 작은 색 네모
			UI.text( g, e.getKey().name + "  ×" + e.getValue(), contents.x + 40, y, 20, Color.WHITE );   // "재료이름 ×개수"
			y += 32;   // 다음 줄
		}
	}

	// 주문 메모 (무엇을 주문했는지 + 남은 시간)
	private void drawMemo( Graphics2D g )   // 주문 메모를 그리는 메소드
	{
		UI.box( g, memo );   // 상자
		if ( customer == null || customer.order == null ) return;   // 손님이나 주문이 없으면 그리지 않음
		UI.text( g, "주문 : " + customer.type.name, memo.x + 14, memo.y + 32, 20, UI.GOLD );   // 손님 종류
		// 주문 대사 (여러 줄)
		UI.paragraph( g, customer.order.text, memo.x + 14, memo.y + 66, 17, memo.width - 28, 26, Color.WHITE );
		if ( customer.order.timeLimit > 0 ) {   // 제한 시간이 있으면
			double ratio = customer.timeLeft / customer.order.timeLimit;   // 남은 시간 비율
			// 50% 넘으면 초록, 25% 넘으면 주황, 아니면 빨강
			Color c = ratio > 0.5 ? UI.GREEN : ratio > 0.25 ? UI.ORANGE : UI.RED;
			// 시간 막대
			UI.gauge( g, new Rectangle( memo.x + 14, memo.y + memo.height - 30, memo.width - 28, 14 ), ratio, c );
			// 남은 초
			UI.text( g, (int) Math.ceil( customer.timeLeft ) + "초", memo.x + memo.width - 60, memo.y + memo.height - 40, 16, Color.WHITE );
		} else {   // 시간 제한이 없으면 (서하)
			UI.text( g, "시간 제한 없음 ♥", memo.x + 14, memo.y + memo.height - 18, 16, UI.PINK );   // 안내 글
		}
	}

	// 열린 셰이커 + 안의 액체
	// [이미지] texture/shaker/shaker_open.png  <- 셰이커(유리, 뚜껑 없음) 사진 필요 (현재 임시)
	private void drawShakerOpen( Graphics2D g )   // 뚜껑 열린 셰이커를 그리는 메소드 (액체가 차오름)
	{
		// 액체 : 원래 도트 그림의 유리 안쪽(세로 24~67칸)을 넣은 양만큼 아래부터 채운다
		if ( !mix.isEmpty() ) {   // 재료가 있으면
			g.setColor( mix.color() );   // 액체 색
			// 재료 개수만큼 액체 윗면 높이 계산 (도트 줄 번호)
			int top = 67 - (int) Math.round( 43.0 * mix.total() / Mix.MAX );
			for ( int row = Math.max( 25, top ); row <= 67; row++ ) {   // 윗면부터 바닥(67줄)까지 한 줄씩
				int sh = ( row - 24 ) / 12;                 // 아래로 갈수록 좁아지는 모양
				int x0 = 4 + sh, x1 = 25 - sh;   // 이 줄의 왼쪽/오른쪽 끝 칸
				g.fillRect( SHX + x0 * PX, SHY + row * PX, ( x1 - x0 + 1 ) * PX, PX );   // 한 줄을 도트 크기로 칠함
			}
		}
		// 셰이커 그림 (액체 위에 덮어서 셰이커 안에 든 것처럼 보임)
		g.drawImage( UI.image( "shaker/shaker_open.png" ), SHX, SHY, null );
		if ( !mix.isEmpty() && ( frames / 30 ) % 2 == 0 )   // 재료가 있으면 30프레임마다 깜빡
			UI.center( g, "흔들기!", SHX + 75, SHY - 14, 20, UI.GOLD );   // "흔들기!" 안내
	}

	// 닫힌 셰이커 (dx, dy 만큼 움직이고 angle 만큼 기울여서)
	// [이미지] texture/shaker/shaker_closed.png  <- 뚜껑 닫힌 셰이커 사진 필요 (현재 임시)
	// 뚜껑 닫힌 셰이커를 옮기고 돌려서 그리는 메소드
	private void drawShakerClosed( Graphics2D g, double dx, double dy, double angle )
	{
		BufferedImage img = UI.image( "shaker/shaker_closed.png" );   // 닫힌 셰이커 그림
		AffineTransform at = g.getTransform();   // 원래 변환 기억
		g.translate( SHX + 75 + dx, SHY + 180 + dy );   // 셰이커 중심 + 흔들림만큼 원점 옮기기
		g.rotate( angle );   // 기울이기
		g.drawImage( img, -img.getWidth() / 2, -img.getHeight() / 2, null );   // 중심 기준으로 그림
		g.setTransform( at );   // 변환 원래대로
	}

	// 흔드는 연출 : 위아래 + 좌우로 크게 흔들기, 처음과 끝은 약하게
	private void drawShaking( Graphics2D g )   // 흔드는 모습을 그리는 메소드
	{
		double p = frames / 100.0;   // 진행률 0 ~ 1
		double power = Math.sin( Math.min( 1, p * 1.1 ) * Math.PI );    // 0 -> 1 -> 0
		double dx = Math.sin( frames * 0.8 ) * 22 * power;   // 좌우로 흔들림
		double dy = -Math.abs( Math.sin( frames * 0.8 ) ) * 40 * power - 20 * power;   // 위로 튀어 오름
		double angle = Math.sin( frames * 0.8 ) * 0.3 * power;   // 좌우로 기울어짐
		drawShakerClosed( g, dx, dy, angle );   // 흔들린 위치에 셰이커 그리기

		// 잔상 줄 (움직이는 반대쪽)
		g.setColor( new Color( 255, 255, 255, 170 ) );   // 반투명 흰색 (움직임 선)
		int side = Math.sin( frames * 0.8 ) > 0 ? -1 : 1;   // 셰이커 반대쪽
		for ( int i = 0; i < 3; i++ )   // 선 3개
			// 셰이커 옆에 짧은 가로선
			g.fillRect( (int) ( SHX + 75 + dx + side * ( 110 + i * 8 ) ) - 15, (int) ( SHY + 120 + dy + i * 40 ), 30, 5 );
		UI.center( g, "쉐킷 쉐킷!", SHX + 75, SHY - 20, 34, UI.GOLD );   // "쉐킷 쉐킷!"
	}

	// 잔 고르기 화면
	private void drawGlassChoice( Graphics2D g )   // 잔 고르기 창을 그리는 메소드
	{
		g.setColor( new Color( 0, 0, 0, 160 ) );   // 반투명 검정
		g.fillRect( 0, 0, W, H );   // 뒤 화면 어둡게
		UI.center( g, "어떤 잔에 따를까?", W / 2, 190, 40, UI.GOLD );   // 질문
		Glass[] glasses = Glass.values();   // 잔 5종
		for ( int i = 0; i < glasses.length; i++ ) {   // 하나씩
			Rectangle r = glassRects[ i ];   // 칸 위치
			UI.box( g, r );   // 상자
			if ( r.contains( mouse ) ) {   // 마우스가 올라가면
				g.setColor( UI.GOLD );   // 금색
				g.drawRect( r.x - 4, r.y - 4, r.width + 8, r.height + 8 );   // 테두리
			}
			// [이미지] texture/glass/<잔모양>.png  <- 빈 잔 사진 필요 (현재 임시)
			g.drawImage( UI.image( glasses[ i ].emptyImage() ), r.x + 10, r.y + 10, 200, 200, null );   // 빈 잔 그림
			UI.center( g, glasses[ i ].name, r.x + r.width / 2, r.y + 248, 22, Color.WHITE );   // 잔 이름
		}
	}

	// 따르는 연출 : 셰이커가 기울어지고, 잔이 아래부터 차오른다
	private void drawPouring( Graphics2D g )   // 잔에 따르는 모습을 그리는 메소드
	{
		double p = Math.min( 1, frames / 60.0 );   // 진행률 0 ~ 1 (60프레임)
		BufferedImage drink = drinkImage();   // 완성 술 그림
		int gx = W / 2 - 100, gy = 250;   // 잔 위치

		// 잔 (빈 잔 위에 술 그림을 아래부터 p 만큼만 보이게)
		g.drawImage( UI.image( glass.emptyImage() ), gx, gy, 200, 200, null );   // 빈 잔
		Shape oldClip = g.getClip();   // 원래 자르기 영역 기억
		g.clipRect( gx, gy + (int) ( 200 * ( 1 - p ) ), 200, 200 );   // 진행률만큼 아래부터 보이게 자름
		g.drawImage( drink, gx, gy, 200, 200, null );   // 술이 든 잔 (아래부터 차오르는 것처럼 보임)
		g.setClip( oldClip );   // 자르기 원래대로

		// 술 줄기 (셰이커 입구에서 잔까지)
		g.setColor( mix.color() );   // 술 색
		g.fillRect( W / 2 - 5, 200, 10, gy + 80 - 200 );   // 셰이커에서 떨어지는 줄기

		// 기울어진 셰이커 (입구가 잔 쪽으로 오도록 오른쪽 위에서 기울임)
		AffineTransform at = g.getTransform();   // 원래 변환 기억
		g.translate( W / 2 + 170, 142 );     // 이 위치에서 -1.9 라디안 기울이면 입구가 (640, 200) 에 온다
		g.rotate( -1.9 );   // 셰이커 기울이기
		BufferedImage s = UI.image( "shaker/shaker_open.png" );   // 열린 셰이커 그림
		g.drawImage( s, -s.getWidth() / 2, -s.getHeight() / 2, null );   // 중심 기준으로 그림
		g.setTransform( at );   // 변환 원래대로
	}

	// 완성! 결과 보여 주기
	private void drawDone( Graphics2D g )   // 완성된 술을 그리는 메소드
	{
		Recipe made = mix.findRecipe();   // 만든 술이 어떤 레시피인지
		String name = made != null ? made.name : "알 수 없는 술";   // 없으면 "알 수 없는 술"
		g.setColor( new Color( 0, 0, 0, 120 ) );   // 반투명 검정
		g.fillOval( W / 2 - 160, 200, 320, 260 );   // 술 뒤 둥근 그림자
		// [이미지] texture/drink/<칵테일>/<칵테일>_<잔>.png  (사용자가 준 그림. 알 수 없는 술이면 모자이크)
		g.drawImage( drinkImage(), W / 2 - 100, 240, 200, 200, null );   // 술 그림
		UI.center( g, name, W / 2, 228, 32, UI.GOLD );   // 술 이름
		UI.center( g, glass.name, W / 2, 462, 18, UI.CREAM );   // 잔 이름
		UI.button( g, serveBtn, "서빙하기 ▶", mouse, true );   // 서빙 버튼
		UI.button( g, remakeBtn, "다시 만들기", mouse, true );   // 다시 만들기 버튼
	}

	// 완성된 술 그림 : 레시피와 정확히 맞으면 그 그림,
	//                  아니면 "알 수 없는 술" -> 가장 비슷한 술 그림을 모자이크 처리
	private BufferedImage drinkImage()   // 완성 술 그림을 고르는 메소드
	{
		Recipe made = mix.findRecipe();   // 만든 술이 어떤 레시피인지
		if ( made != null ) return UI.image( made.drinkImage( glass ) );   // 레시피가 있으면 그 칵테일 + 잔 그림
		return UI.mosaic( mix.closest().drinkImage( glass ), 10 );   // 없으면 가장 비슷한 칵테일 그림을 모자이크로
	}

	// 레시피 보기
	//  - 레시피 북을 사기 전 : "레시피 메모" (지금 만들 수 있는 럼 칵테일만)
	//  - 레시피 북을 산 뒤   : 21종 전부. 아직 해금 안 된 술의 칵테일은 어둡게 + "해금 필요"
	private void drawBook( Graphics2D g )   // 레시피 북을 그리는 메소드
	{
		GameData d = game.data();   // 게임 데이터
		g.setColor( new Color( 0, 0, 0, 170 ) );   // 반투명 검정
		g.fillRect( 0, 0, W, H );   // 뒤 화면 어둡게
		Rectangle r = new Rectangle( 70, 50, 1140, 620 );   // 책 영역
		UI.box( g, r );   // 상자
		// 제목 (북이 없으면 "레시피 메모")
		UI.center( g, d.recipeBook ? "레시피 북" : "레시피 메모", W / 2, 96, 34, UI.GOLD );
		UI.text( g, "숫자 = 클릭 횟수", r.x + 20, r.y + 40, 16, UI.CREAM );   // 왼쪽 위 안내
		UI.text( g, "아무 곳이나 클릭", r.x + r.width - 230, r.y + 40, 16, UI.CREAM );   // 오른쪽 위 안내

		ArrayList<Recipe> menu = new ArrayList<>();   // 보여 줄 레시피 목록
		for ( Recipe rc : Recipe.values() )   // 21가지 레시피 중
			if ( d.recipeBook || rc.isAvailable( d ) )   // 북이 있으면 전부, 없으면 지금 만들 수 있는 것만
				menu.add( rc );   // 추가
		for ( int i = 0; i < menu.size(); i++ ) {   // 하나씩
			Recipe rc = menu.get( i );   // 레시피
			boolean open = rc.isAvailable( d );   // 지금 만들 수 있는지
			int col = i / 11, row = i % 11;   // 11개씩 두 열 (열, 행)
			int x = r.x + 30 + col * 560, y = r.y + 100 + row * 47;   // 칸 위치
			UI.text( g, rc.name, x, y, 20, open ? UI.GOLD : new Color( 130, 120, 110 ) );   // 이름 (못 만들면 회색)
			// 잔 이름
			UI.text( g, rc.glass.name, x + 380, y, 16, open ? new Color( 150, 210, 240 ) : new Color( 100, 110, 120 ) );
			// 재료 글 (못 만들면 "해금 필요" 덧붙임)
			UI.text( g, rc.partsText() + ( open ? "" : "   (" + rc.baseSpirit().name + " 해금 필요)" ),
			         x + 10, y + 21, 15, open ? Color.WHITE : new Color( 140, 130, 130 ) );   // 위치와 색
		}
		if ( !d.recipeBook )   // 북이 없으면
			UI.center( g, "레시피 북 구매 시, 새 술을 해금 가능",   // 아래쪽 안내
			           W / 2, r.y + r.height - 24, 18, UI.PINK );   // 위치와 색
	}
}
