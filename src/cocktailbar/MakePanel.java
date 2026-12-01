package cocktailbar;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Map;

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
public class MakePanel extends ViewPanel
{
	private enum State { ADDING, SHAKING, GLASS, POURING, DONE }

	// 셰이커 위치 (그림 150x360, 원래 도트 30x72 를 5배)
	private static final int SHX = 565, SHY = 170, PX = 5;
	private final Rectangle shakerRect = new Rectangle( SHX, SHY, 150, 360 );

	private final EnumMap<Ingredient, Rectangle> slots = new EnumMap<>( Ingredient.class );
	private final Rectangle[] glassRects = new Rectangle[ 5 ];
	private final Rectangle memo      = new Rectangle( 810, 150, 240, 230 );
	private final Rectangle contents  = new Rectangle( 240, 150, 230, 330 );
	private final Rectangle bookBtn   = new Rectangle( 810, 400, 240, 52 );
	private final Rectangle shakeBtn  = new Rectangle( 810, 466, 240, 52 );
	private final Rectangle clearBtn  = new Rectangle( 250, 494, 210, 46 );
	private final Rectangle serveBtn  = new Rectangle( 520, 474, 240, 60 );
	private final Rectangle remakeBtn = new Rectangle( 520, 548, 240, 40 );

	private Customer customer;
	private final Mix mix = new Mix();
	private Glass glass;
	private State state = State.ADDING;
	private int frames;
	private boolean bookOpen;           // 레시피 북을 펼쳤는가
	private String toast = "";
	private int toastFrames;

	public MakePanel( Game game )
	{
		super( game );

		// ---- 기본 술 5칸 (참고 그림 4번의 네모 5개) ----
		slots.put( Ingredient.GIN,     new Rectangle( 60,   140, 150, 214 ) );
		slots.put( Ingredient.RUM,     new Rectangle( 60,   372, 150, 214 ) );
		slots.put( Ingredient.VODKA,   new Rectangle( 1070, 140, 150, 214 ) );
		slots.put( Ingredient.TEQUILA, new Rectangle( 1070, 372, 150, 214 ) );
		slots.put( Ingredient.WHISKY,  new Rectangle( 500,  596, 280, 116 ) );

		// ---- 부재료 17칸 : 맨 위 선반에 한 줄로 ----
		ArrayList<Ingredient> mixers = Ingredient.mixers();
		for ( int i = 0; i < mixers.size(); i++ )
			slots.put( mixers.get( i ), new Rectangle( 45 + i * 70, 10, 66, 106 ) );

		// ---- 잔 고르기 카드 5장 ----
		for ( int i = 0; i < 5; i++ )
			glassRects[ i ] = new Rectangle( 65 + i * 235, 230, 220, 270 );
	}

	// 바 화면에서 "만들러 가기" 를 누르면 불린다
	public void begin( Customer c )
	{
		customer = c;
		c.timeLeft = c.order.timeLimit;      // 제한 시간은 여기서부터 흐른다
		mix.clear();
		glass = null;
		bookOpen = false;
		setState( State.ADDING );
	}

	// 시간 초과로 강제로 끝날 때
	public void abort()
	{
		mix.clear();
		bookOpen = false;
		setState( State.ADDING );
	}

	private void setState( State s )
	{
		state = s;
		frames = 0;
	}

	private void showToast( String s )
	{
		toast = s;
		toastFrames = 120;
	}

	// ==================================================================
	//  입력
	// ==================================================================
	@Override
	public void onClick( Point p )
	{
		if ( bookOpen ) {                     // 레시피 북은 아무 데나 누르면 닫힌다
			bookOpen = false;
			return;
		}
		switch ( state ) {
			case ADDING:
				for ( Map.Entry<Ingredient, Rectangle> e : slots.entrySet() )
					if ( e.getValue().contains( p ) ) {
						if ( game.data().isUnlocked( e.getKey() ) ) addIngredient( e.getKey() );
						else showToast( e.getKey().name + " : 술 해금 필요!" );
						return;
					}
				if ( shakerRect.contains( p ) || shakeBtn.contains( p ) ) startShake();
				else if ( clearBtn.contains( p ) && !mix.isEmpty() ) {
					mix.clear();
					game.data().todayRemakes++;
					showToast( "셰이커 비움" );
				}
				else if ( bookBtn.contains( p ) ) bookOpen = true;
				break;

			case GLASS:
				for ( int i = 0; i < glassRects.length; i++ )
					if ( glassRects[ i ].contains( p ) ) {
						glass = Glass.values()[ i ];
						setState( State.POURING );
					}
				break;

			case DONE:
				if ( serveBtn.contains( p ) ) game.serve( mix, glass );
				else if ( remakeBtn.contains( p ) ) {
					mix.clear();
					game.data().todayRemakes++;          // 다시 만들기 횟수 -> 공과금 증가
					setState( State.ADDING );
				}
				break;

			default: break;
		}
	}

	private void addIngredient( Ingredient ing )
	{
		if ( mix.total() >= Mix.MAX ) {
			showToast( "셰이커 최대치 도달!" );
			return;
		}
		try {
			game.data().useStock( ing );     // 재고가 없으면 여기서 예외가 던져진다
			mix.add( ing );
		} catch ( GameData.OutOfStockException e ) {
			showToast( e.getMessage() );
		}
	}

	private void startShake()
	{
		if ( mix.isEmpty() ) {
			showToast( "재료를 먼저 넣어 주세요!" );
			return;
		}
		setState( State.SHAKING );
	}

	@Override
	public void update()
	{
		game.bar.tickPatience();                // 칵테일을 만드는 동안 손님의 제한 시간이 흐른다
		frames++;
		if ( toastFrames > 0 ) toastFrames--;
		if ( state == State.SHAKING && frames >= 100 ) setState( State.GLASS );     // 약 1.7초 흔들기
		if ( state == State.POURING && frames >= 70 ) setState( State.DONE );       // 약 1.2초 따르기
	}

	// ==================================================================
	//  그리기
	// ==================================================================
	@Override
	protected void draw( Graphics2D g )
	{
		// [이미지] texture/background/make.png  <- 작업대(제조 화면) 배경 사진 필요 (현재 임시)
		g.drawImage( UI.image( "background/make.png" ), 0, 0, W, H, null );

		drawSlots( g );
		drawContents( g );
		drawMemo( g );

		boolean adding = state == State.ADDING;
		UI.button( g, bookBtn, game.data().recipeBook ? "레시피 북" : "레시피 메모", mouse, adding );
		UI.button( g, shakeBtn, "흔들기!", mouse, adding && !mix.isEmpty() );
		UI.button( g, clearBtn, "비우기", mouse, adding && !mix.isEmpty() );

		switch ( state ) {
			case ADDING:  drawShakerOpen( g ); break;
			case SHAKING: drawShaking( g ); break;
			case GLASS:   drawShakerClosed( g, 0, 0, 0 ); drawGlassChoice( g ); break;
			case POURING: drawPouring( g ); break;
			case DONE:    drawDone( g ); break;
		}

		if ( game.data().day <= 3 && adding )
			UI.shadow( g, "재료 클릭 → shake! → 잔 고르기 → 서빙!", 240, 575, 18, UI.CREAM );

		if ( bookOpen ) drawBook( g );

		if ( toastFrames > 0 ) {
			g.setColor( new Color( 0, 0, 0, 190 ) );
			g.fillRect( 290, 124, 700, 44 );
			UI.center( g, toast, W / 2, 155, 22, UI.GOLD );
		}
	}

	// 재료 칸들 (기본 술 5 + 부재료 17)
	private void drawSlots( Graphics2D g )
	{
		GameData d = game.data();
		for ( Map.Entry<Ingredient, Rectangle> e : slots.entrySet() ) {
			Ingredient ing = e.getKey();
			Rectangle r = e.getValue();
			boolean hover = state == State.ADDING && r.contains( mouse );
			int stock = d.stockOf( ing );

			// 칸 배경
			g.setColor( hover ? UI.GOLD : new Color( 20, 14, 16 ) );
			g.fillRect( r.x - 3, r.y - 3, r.width + 6, r.height + 6 );
			g.setColor( new Color( 52, 38, 34, 235 ) );
			g.fillRect( r.x, r.y, r.width, r.height );

			// [이미지] texture/bottle/*.png , texture/mixer/*.png  (Ingredient.java 참고)
			BufferedImage img = UI.image( ing.image );
			Composite old = g.getComposite();
			if ( stock <= 0 ) g.setComposite( AlphaComposite.getInstance( AlphaComposite.SRC_OVER, 0.3f ) );

			if ( ing == Ingredient.WHISKY ) {
				// 아래 가운데 칸은 가로로 넓어서 병을 눕혀서 그린다
				AffineTransform at = g.getTransform();
				g.translate( r.x + 95, r.y + r.height / 2 );
				g.rotate( -Math.PI / 2 );
				g.drawImage( img, -img.getWidth() / 2, -img.getHeight() / 2, null );
				g.setTransform( at );
				g.setComposite( old );
				UI.shadow( g, ing.name, r.x + 175, r.y + 50, 24, Color.WHITE );
				UI.shadow( g, "재고 " + stock, r.x + 175, r.y + 84, 18, stock > 0 ? UI.CREAM : UI.RED );
			} else if ( ing.base ) {
				g.drawImage( img, r.x + ( r.width - img.getWidth() ) / 2, r.y + 8, null );
				g.setComposite( old );
				UI.shadow( g, ing.name, r.x + 12, r.y + r.height - 14, 22, Color.WHITE );
				UI.shadow( g, "×" + stock, r.x + r.width - 52, r.y + r.height - 14, 18, stock > 0 ? UI.CREAM : UI.RED );
			} else {
				g.drawImage( img, r.x + ( r.width - img.getWidth() ) / 2, r.y + 2, null );
				g.setComposite( old );
				g.setFont( UI.font( 13 ) );
				int w = g.getFontMetrics().stringWidth( ing.name );
				UI.shadow( g, ing.name, r.x + ( r.width - w ) / 2, r.y + 94, 13, Color.WHITE );
				UI.shadow( g, "" + stock, r.x + 4, r.y + 16, 13, stock > 0 ? UI.CREAM : UI.RED );
			}

			// 해금 안 된 기본 술 : 어둡게 덮고 "술 해금 필요"
			if ( !d.isUnlocked( ing ) ) {
				g.setColor( new Color( 0, 0, 0, 190 ) );
				g.fillRect( r.x, r.y, r.width, r.height );
				UI.center( g, "술 해금", r.x + r.width / 2, r.y + r.height / 2 - 4, 22, UI.GOLD );
				UI.center( g, "필요", r.x + r.width / 2, r.y + r.height / 2 + 24, 22, UI.GOLD );
			}
		}
	}

	// 셰이커에 들어간 재료 목록
	private void drawContents( Graphics2D g )
	{
		UI.box( g, contents );
		UI.text( g, "셰이커 속 재료", contents.x + 16, contents.y + 34, 20, UI.GOLD );
		UI.text( g, mix.total() + " / " + Mix.MAX, contents.x + 170, contents.y + 34, 16, UI.CREAM );
		int y = contents.y + 72;
		if ( mix.isEmpty() )
			UI.text( g, "(비어 있음)", contents.x + 16, y, 18, new Color( 160, 150, 150 ) );
		for ( Map.Entry<Ingredient, Integer> e : mix.parts().entrySet() ) {
			g.setColor( e.getKey().color );
			g.fillRect( contents.x + 16, y - 15, 14, 14 );
			UI.text( g, e.getKey().name + "  ×" + e.getValue(), contents.x + 40, y, 20, Color.WHITE );
			y += 32;
		}
	}

	// 주문 메모 (무엇을 주문했는지 + 남은 시간)
	private void drawMemo( Graphics2D g )
	{
		UI.box( g, memo );
		if ( customer == null || customer.order == null ) return;
		UI.text( g, "주문 : " + customer.type.name, memo.x + 14, memo.y + 32, 20, UI.GOLD );
		UI.paragraph( g, customer.order.text, memo.x + 14, memo.y + 66, 17, memo.width - 28, 26, Color.WHITE );
		if ( customer.order.timeLimit > 0 ) {
			double ratio = customer.timeLeft / customer.order.timeLimit;
			Color c = ratio > 0.5 ? UI.GREEN : ratio > 0.25 ? UI.ORANGE : UI.RED;
			UI.gauge( g, new Rectangle( memo.x + 14, memo.y + memo.height - 30, memo.width - 28, 14 ), ratio, c );
			UI.text( g, (int) Math.ceil( customer.timeLeft ) + "초", memo.x + memo.width - 60, memo.y + memo.height - 40, 16, Color.WHITE );
		} else {
			UI.text( g, "시간 제한 없음 ♥", memo.x + 14, memo.y + memo.height - 18, 16, UI.PINK );
		}
	}

	// 열린 셰이커 + 안의 액체
	// [이미지] texture/shaker/shaker_open.png  <- 셰이커(유리, 뚜껑 없음) 사진 필요 (현재 임시)
	private void drawShakerOpen( Graphics2D g )
	{
		// 액체 : 원래 도트 그림의 유리 안쪽(세로 24~67칸)을 넣은 양만큼 아래부터 채운다
		if ( !mix.isEmpty() ) {
			g.setColor( mix.color() );
			int top = 67 - (int) Math.round( 43.0 * mix.total() / Mix.MAX );
			for ( int row = Math.max( 25, top ); row <= 67; row++ ) {
				int sh = ( row - 24 ) / 12;                 // 아래로 갈수록 좁아지는 모양
				int x0 = 4 + sh, x1 = 25 - sh;
				g.fillRect( SHX + x0 * PX, SHY + row * PX, ( x1 - x0 + 1 ) * PX, PX );
			}
		}
		g.drawImage( UI.image( "shaker/shaker_open.png" ), SHX, SHY, null );
		if ( !mix.isEmpty() && ( frames / 30 ) % 2 == 0 )
			UI.center( g, "흔들기!", SHX + 75, SHY - 14, 20, UI.GOLD );
	}

	// 닫힌 셰이커 (dx, dy 만큼 움직이고 angle 만큼 기울여서)
	// [이미지] texture/shaker/shaker_closed.png  <- 뚜껑 닫힌 셰이커 사진 필요 (현재 임시)
	private void drawShakerClosed( Graphics2D g, double dx, double dy, double angle )
	{
		BufferedImage img = UI.image( "shaker/shaker_closed.png" );
		AffineTransform at = g.getTransform();
		g.translate( SHX + 75 + dx, SHY + 180 + dy );
		g.rotate( angle );
		g.drawImage( img, -img.getWidth() / 2, -img.getHeight() / 2, null );
		g.setTransform( at );
	}

	// 흔드는 연출 : 위아래 + 좌우로 크게 흔들기, 처음과 끝은 약하게
	private void drawShaking( Graphics2D g )
	{
		double p = frames / 100.0;
		double power = Math.sin( Math.min( 1, p * 1.1 ) * Math.PI );    // 0 -> 1 -> 0
		double dx = Math.sin( frames * 0.8 ) * 22 * power;
		double dy = -Math.abs( Math.sin( frames * 0.8 ) ) * 40 * power - 20 * power;
		double angle = Math.sin( frames * 0.8 ) * 0.3 * power;
		drawShakerClosed( g, dx, dy, angle );

		// 잔상 줄 (움직이는 반대쪽)
		g.setColor( new Color( 255, 255, 255, 170 ) );
		int side = Math.sin( frames * 0.8 ) > 0 ? -1 : 1;
		for ( int i = 0; i < 3; i++ )
			g.fillRect( (int) ( SHX + 75 + dx + side * ( 110 + i * 8 ) ) - 15, (int) ( SHY + 120 + dy + i * 40 ), 30, 5 );
		UI.center( g, "쉐킷 쉐킷!", SHX + 75, SHY - 20, 34, UI.GOLD );
	}

	// 잔 고르기 화면
	private void drawGlassChoice( Graphics2D g )
	{
		g.setColor( new Color( 0, 0, 0, 160 ) );
		g.fillRect( 0, 0, W, H );
		UI.center( g, "어떤 잔에 따를까?", W / 2, 190, 40, UI.GOLD );
		Glass[] glasses = Glass.values();
		for ( int i = 0; i < glasses.length; i++ ) {
			Rectangle r = glassRects[ i ];
			UI.box( g, r );
			if ( r.contains( mouse ) ) {
				g.setColor( UI.GOLD );
				g.drawRect( r.x - 4, r.y - 4, r.width + 8, r.height + 8 );
			}
			// [이미지] texture/glass/<잔모양>.png  <- 빈 잔 사진 필요 (현재 임시)
			g.drawImage( UI.image( glasses[ i ].emptyImage() ), r.x + 10, r.y + 10, 200, 200, null );
			UI.center( g, glasses[ i ].name, r.x + r.width / 2, r.y + 248, 22, Color.WHITE );
		}
	}

	// 따르는 연출 : 셰이커가 기울어지고, 잔이 아래부터 차오른다
	private void drawPouring( Graphics2D g )
	{
		double p = Math.min( 1, frames / 60.0 );
		BufferedImage drink = drinkImage();
		int gx = W / 2 - 100, gy = 250;

		// 잔 (빈 잔 위에 술 그림을 아래부터 p 만큼만 보이게)
		g.drawImage( UI.image( glass.emptyImage() ), gx, gy, 200, 200, null );
		Shape oldClip = g.getClip();
		g.clipRect( gx, gy + (int) ( 200 * ( 1 - p ) ), 200, 200 );
		g.drawImage( drink, gx, gy, 200, 200, null );
		g.setClip( oldClip );

		// 술 줄기 (셰이커 입구에서 잔까지)
		g.setColor( mix.color() );
		g.fillRect( W / 2 - 5, 200, 10, gy + 80 - 200 );

		// 기울어진 셰이커 (입구가 잔 쪽으로 오도록 오른쪽 위에서 기울임)
		AffineTransform at = g.getTransform();
		g.translate( W / 2 + 170, 142 );     // 이 위치에서 -1.9 라디안 기울이면 입구가 (640, 200) 에 온다
		g.rotate( -1.9 );
		BufferedImage s = UI.image( "shaker/shaker_open.png" );
		g.drawImage( s, -s.getWidth() / 2, -s.getHeight() / 2, null );
		g.setTransform( at );
	}

	// 완성! 결과 보여 주기
	private void drawDone( Graphics2D g )
	{
		Recipe made = mix.findRecipe();
		String name = made != null ? made.name : "알 수 없는 술";
		g.setColor( new Color( 0, 0, 0, 120 ) );
		g.fillOval( W / 2 - 160, 200, 320, 260 );
		// [이미지] texture/drink/<칵테일>/<칵테일>_<잔>.png  (사용자가 준 그림. 알 수 없는 술이면 모자이크)
		g.drawImage( drinkImage(), W / 2 - 100, 240, 200, 200, null );
		UI.center( g, name, W / 2, 228, 32, UI.GOLD );
		UI.center( g, glass.name, W / 2, 462, 18, UI.CREAM );
		UI.button( g, serveBtn, "서빙하기 ▶", mouse, true );
		UI.button( g, remakeBtn, "다시 만들기", mouse, true );
	}

	// 완성된 술 그림 : 레시피와 정확히 맞으면 그 그림,
	//                  아니면 "알 수 없는 술" -> 가장 비슷한 술 그림을 모자이크 처리
	private BufferedImage drinkImage()
	{
		Recipe made = mix.findRecipe();
		if ( made != null ) return UI.image( made.drinkImage( glass ) );
		return UI.mosaic( mix.closest().drinkImage( glass ), 10 );
	}

	// 레시피 보기
	//  - 레시피 북을 사기 전 : "레시피 메모" (지금 만들 수 있는 럼 칵테일만)
	//  - 레시피 북을 산 뒤   : 21종 전부. 아직 해금 안 된 술의 칵테일은 어둡게 + "해금 필요"
	private void drawBook( Graphics2D g )
	{
		GameData d = game.data();
		g.setColor( new Color( 0, 0, 0, 170 ) );
		g.fillRect( 0, 0, W, H );
		Rectangle r = new Rectangle( 70, 50, 1140, 620 );
		UI.box( g, r );
		UI.center( g, d.recipeBook ? "레시피 북" : "레시피 메모", W / 2, 96, 34, UI.GOLD );
		UI.text( g, "숫자 = 클릭 횟수", r.x + 20, r.y + 40, 16, UI.CREAM );
		UI.text( g, "아무 곳이나 클릭", r.x + r.width - 230, r.y + 40, 16, UI.CREAM );

		ArrayList<Recipe> menu = new ArrayList<>();
		for ( Recipe rc : Recipe.values() )
			if ( d.recipeBook || rc.isAvailable( d ) )
				menu.add( rc );
		for ( int i = 0; i < menu.size(); i++ ) {
			Recipe rc = menu.get( i );
			boolean open = rc.isAvailable( d );
			int col = i / 11, row = i % 11;
			int x = r.x + 30 + col * 560, y = r.y + 100 + row * 47;
			UI.text( g, rc.name, x, y, 20, open ? UI.GOLD : new Color( 130, 120, 110 ) );
			UI.text( g, rc.glass.name, x + 380, y, 16, open ? new Color( 150, 210, 240 ) : new Color( 100, 110, 120 ) );
			UI.text( g, rc.partsText() + ( open ? "" : "   (" + rc.baseSpirit().name + " 해금 필요)" ),
			         x + 10, y + 21, 15, open ? Color.WHITE : new Color( 140, 130, 130 ) );
		}
		if ( !d.recipeBook )
			UI.center( g, "레시피 북 구매 시, 새 술을 해금 가능",
			           W / 2, r.y + r.height - 24, 18, UI.PINK );
	}
}
