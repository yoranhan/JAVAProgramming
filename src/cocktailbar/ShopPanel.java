package cocktailbar;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;

// ===================================================================
//  하루 결산 화면
// ===================================================================
//  왼쪽 위   : 오늘 결과 (매출, 공과금 = 수도세·전기세·부가세, 만족/보통/불만, 평판, 10억 진행도)
//  왼쪽 아래 : 레시피 북 + 업그레이드 3종
//  오른쪽 위 : 술 해금 (레시피 북을 산 뒤에만 가능)
//  오른쪽    : 재고 구매 (해금된 기본 술 + 부재료, 한 번에 10개씩)
//  오른쪽 아래 : [다음 날 영업 시작]
//  사고팔 때마다 자동 저장된다.
public class ShopPanel extends ViewPanel
{
	private final Rectangle summary = new Rectangle( 40, 76, 560, 262 );
	private final Rectangle bookCard = new Rectangle( 40, 356, 560, 76 );
	private final Rectangle bookBtn  = new Rectangle( 420, 368, 166, 50 );
	private final Rectangle[] upgradeCards = new Rectangle[ Upgrade.values().length ];
	private final Rectangle[] upgradeBtns = new Rectangle[ Upgrade.values().length ];
	private final Rectangle unlockArea = new Rectangle( 630, 76, 610, 110 );
	private final Rectangle[] unlockBtns = new Rectangle[ 4 ];      // 진, 보드카, 데킬라, 위스키
	private final ArrayList<Ingredient> lockable = new ArrayList<>();
	private final Rectangle nextBtn = new Rectangle( 880, 646, 360, 60 );

	// 재고 카드 (화면을 그릴 때마다 해금 상태에 맞춰 다시 계산)
	private final ArrayList<Ingredient> stockItems = new ArrayList<>();
	private final ArrayList<Rectangle> stockBtns = new ArrayList<>();

	private String toast = "";
	private int toastFrames;

	public ShopPanel( Game game )
	{
		super( game );
		for ( int i = 0; i < upgradeCards.length; i++ ) {
			upgradeCards[ i ] = new Rectangle( 40, 446 + i * 88, 560, 76 );
			upgradeBtns[ i ] = new Rectangle( 420, 446 + i * 88 + 13, 166, 50 );
		}
		for ( Ingredient ing : Ingredient.bases() )
			if ( ing != Ingredient.RUM ) lockable.add( ing );
		for ( int i = 0; i < 4; i++ )
			unlockBtns[ i ] = new Rectangle( 640 + i * 150 + 32, 76 + 62, 108, 36 );
	}

	public void enter()
	{
		toastFrames = 0;
	}

	@Override
	public void update()
	{
		if ( toastFrames > 0 ) toastFrames--;
	}

	// 재고 카드 위치 계산 : 4칸씩 줄 맞춤
	private void layoutStock()
	{
		GameData d = game.data();
		stockItems.clear();
		stockBtns.clear();
		for ( Ingredient ing : Ingredient.values() )
			if ( d.isUnlocked( ing ) ) stockItems.add( ing );
		for ( int i = 0; i < stockItems.size(); i++ ) {
			int col = i % 4, row = i / 4;
			stockBtns.add( new Rectangle( 630 + col * 153 + 4, 206 + row * 70 + 30, 140, 32 ) );
		}
	}

	@Override
	public void onClick( Point p )
	{
		GameData d = game.data();

		// 레시피 북
		if ( bookBtn.contains( p ) && !d.recipeBook ) {
			if ( d.buyRecipeBook() ) { showToast( "레시피 북 구매!" ); d.save(); }
			else showToast( "돈 부족" );
		}
		// 술 해금
		for ( int i = 0; i < lockable.size(); i++ )
			if ( unlockBtns[ i ].contains( p ) ) {
				Ingredient ing = lockable.get( i );
				if ( !d.recipeBook ) showToast( "레시피 북을 먼저 구매하세요!" );
				else if ( d.isUnlocked( ing ) ) showToast( "이미 해금했어요." );
				else if ( d.unlockSpirit( ing ) ) { showToast( ing.name + " 해금! 내일부터 새 메뉴 주문이 들어와요." ); d.save(); }
				else showToast( "돈 부족" );
			}
		// 업그레이드
		Upgrade[] ups = Upgrade.values();
		for ( int i = 0; i < ups.length; i++ )
			if ( upgradeBtns[ i ].contains( p ) ) {
				if ( d.level( ups[ i ] ) >= ups[ i ].maxLevel ) showToast( "이미 최고 레벨입니다." );
				else if ( d.buyUpgrade( ups[ i ] ) ) { showToast( ups[ i ].name + " 완료!" ); d.save(); }
				else showToast( "돈 부족" );
			}
		// 재고
		layoutStock();
		for ( int i = 0; i < stockBtns.size(); i++ )
			if ( stockBtns.get( i ).contains( p ) ) {
				Ingredient ing = stockItems.get( i );
				if ( d.buyStock( ing ) ) { showToast( ing.name + " +" + Ingredient.PACK_SIZE + "개" ); d.save(); }
				else showToast( "돈 부족" );
			}
		if ( nextBtn.contains( p ) )
			game.startDay();
	}

	private void showToast( String s )
	{
		toast = s;
		toastFrames = 100;
	}

	@Override
	protected void draw( Graphics2D g )
	{
		GameData d = game.data();
		// [이미지] texture/background/shop.png  <- 결산(가게 사무실) 배경 사진 필요 (현재 임시)
		g.drawImage( UI.image( "background/shop.png" ), 0, 0, W, H, null );
		UI.shadow( g, ( d.day - 1 ) + "일차 영업 결산", 40, 54, 32, UI.GOLD );

		drawSummary( g, d );

		// ---------- 레시피 북 ----------
		UI.box( g, bookCard );
		UI.text( g, "레시피 북", bookCard.x + 16, bookCard.y + 32, 22, UI.GOLD );
		UI.text( g, "새 기본 술 해금 가능", bookCard.x + 16, bookCard.y + 62, 16, Color.WHITE );
		UI.button( g, bookBtn, d.recipeBook ? "보유 중" : UI.won( GameData.RECIPE_BOOK_PRICE ), mouse,
		           !d.recipeBook && d.money >= GameData.RECIPE_BOOK_PRICE );

		// ---------- 업그레이드 ----------
		Upgrade[] ups = Upgrade.values();
		for ( int i = 0; i < ups.length; i++ ) {
			Upgrade u = ups[ i ];
			Rectangle r = upgradeCards[ i ];
			int lv = d.level( u );
			UI.box( g, r );
			UI.text( g, u.name, r.x + 16, r.y + 32, 22, UI.GOLD );
			UI.text( g, "Lv " + lv + " / " + u.maxLevel, r.x + 230, r.y + 32, 18, UI.CREAM );
			UI.text( g, u.desc, r.x + 16, r.y + 62, 16, Color.WHITE );
			boolean max = lv >= u.maxLevel;
			UI.button( g, upgradeBtns[ i ], max ? "MAX" : UI.won( u.cost( lv ) ), mouse, !max && d.money >= u.cost( lv ) );
		}

		drawUnlocks( g, d );
		drawStock( g, d );

		UI.button( g, nextBtn, d.day + "일차 영업 시작 ▶", mouse, true );
		if ( toastFrames > 0 ) {
			g.setColor( new Color( 0, 0, 0, 200 ) );
			g.fillRect( 340, 8, 600, 40 );
			UI.center( g, toast, W / 2, 36, 20, UI.GOLD );
		}
	}

	// 오늘 결과 + 공과금
	private void drawSummary( Graphics2D g, GameData d )
	{
		UI.box( g, summary );
		int x = summary.x + 20, y = summary.y + 34;
		UI.text( g, "오늘 매출", x, y, 22, Color.WHITE );
		UI.text( g, "+" + UI.won( d.todayEarn ), x + 140, y, 22, UI.GOLD );

		// 공과금 : 다시 만들기 횟수가 많을수록 늘어난다
		UI.text( g, "수도세 -" + UI.won( d.billWater ) + "    전기세 -" + UI.won( d.billPower )
		            + "    부가세 -" + UI.won( d.billTax ), x, y + 30, 16, new Color( 255, 170, 160 ) );
		UI.text( g, "다시 만들기 " + d.todayRemakes + "회", x, y + 54, 15, new Color( 200, 190, 190 ) );

		UI.text( g, "만족 " + d.todayGood + "   보통 " + d.todayNormal + "   불만 " + d.todayBad, x, y + 88, 18, UI.CREAM );
		UI.text( g, "평판 " + UI.stars( d.reputation() ) + String.format( "  %.2f / 5.0", d.reputation() ), x + 230, y + 88, 18, UI.GOLD );

		UI.text( g, "가진 돈", x, y + 126, 22, Color.WHITE );
		UI.text( g, UI.won( d.money ), x + 110, y + 126, 22, d.money < 100_000 ? UI.RED : Color.WHITE );
		UI.gauge( g, new Rectangle( x, y + 142, 520, 14 ), d.money / (double) GameData.GOAL, UI.GOLD );
		UI.text( g, String.format( "10억까지 %.3f%%", 100.0 * Math.max( 0, d.money ) / GameData.GOAL ), x, y + 178, 15, UI.CREAM );
		if ( d.money < 100_000 )
			UI.text( g, "돈이 마이너스가 되면 파산!", x + 200, y + 178, 15, UI.RED );
		if ( d.heroineVisit > 0 && !d.heroineGone )
			UI.text( g, "♥ 서하 호감도 " + d.affection + " / 100 )",
			         x, y + 208, 16, UI.PINK );
	}

	// 술 해금 (진 / 보드카 / 데킬라 / 위스키)
	private void drawUnlocks( Graphics2D g, GameData d )
	{
		UI.box( g, unlockArea );
		UI.text( g, "술 해금", unlockArea.x + 14, unlockArea.y + 28, 20, UI.GOLD );
		if ( !d.recipeBook ) {
			UI.text( g, "레시피 북으로 새 술을 해금", unlockArea.x + 100, unlockArea.y + 28, 16, UI.PINK );
		}
		for ( int i = 0; i < lockable.size(); i++ ) {
			Ingredient ing = lockable.get( i );
			Rectangle b = unlockBtns[ i ];
			// [이미지] texture/bottle/*.png (작게)
			BufferedImage img = UI.image( ing.image );
			int ih = 60, iw = img.getWidth() * ih / img.getHeight();
			Composite old = g.getComposite();
			if ( !d.isUnlocked( ing ) ) g.setComposite( AlphaComposite.getInstance( AlphaComposite.SRC_OVER, 0.45f ) );
			g.drawImage( img, b.x - 30, unlockArea.y + 42, iw, ih, null );
			g.setComposite( old );
			UI.text( g, ing.name, b.x, unlockArea.y + 56, 17, Color.WHITE );
			if ( d.isUnlocked( ing ) )
				UI.text( g, "해금 완료", b.x, b.y + 24, 16, UI.GREEN );
			else
				UI.button( g, b, UI.won( ing.unlock ), mouse, d.recipeBook && d.money >= ing.unlock );
		}
	}

	// 재고 구매 카드
	private void drawStock( Graphics2D g, GameData d )
	{
		layoutStock();
		UI.text( g, "재고 구매  (" + Ingredient.PACK_SIZE + "개)", 630, 200, 16, UI.CREAM );
		for ( int i = 0; i < stockItems.size(); i++ ) {
			Ingredient ing = stockItems.get( i );
			Rectangle b = stockBtns.get( i );
			Rectangle card = new Rectangle( b.x - 4, b.y - 30, 148, 66 );
			g.setColor( new Color( 20, 14, 16, 225 ) );
			g.fillRect( card.x, card.y, card.width, card.height );
			// [이미지] texture/bottle/*.png , texture/mixer/*.png (작게)
			BufferedImage img = UI.image( ing.image );
			int ih = 26, iw = img.getWidth() * ih / img.getHeight();
			g.drawImage( img, card.x + 4, card.y + 2, iw, ih, null );
			UI.text( g, ing.name, card.x + 26, card.y + 20, 14, Color.WHITE );
			int st = d.stockOf( ing );
			UI.text( g, "×" + st, card.x + 108, card.y + 20, 14, st >= 5 ? UI.CREAM : UI.RED );
			UI.button( g, b, UI.won( ing.packPrice ), mouse, d.money >= ing.packPrice );
		}
	}
}
