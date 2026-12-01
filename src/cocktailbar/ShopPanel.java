package cocktailbar;   // 이 파일이 cocktailbar 패키지에 속한다는 선언

import java.awt.*;   // Rectangle, Color, Composite 같은 AWT 클래스
import java.awt.image.BufferedImage;   // 그림 한 장
import java.util.ArrayList;   // 목록(ArrayList)

// ===================================================================
//  하루 결산 화면
// ===================================================================
//  왼쪽 위   : 오늘 결과 (매출, 공과금 = 수도세·전기세·부가세, 만족/보통/불만, 평판, 10억 진행도)
//  왼쪽 아래 : 레시피 북 + 업그레이드 3종
//  오른쪽 위 : 술 해금 (레시피 북을 산 뒤에만 가능)
//  오른쪽    : 재고 구매 (해금된 기본 술 + 부재료, 한 번에 10개씩)
//  오른쪽 아래 : [다음 날 영업 시작]
//  사고팔 때마다 자동 저장된다.
public class ShopPanel extends ViewPanel   // 하루 결산 + 상점 화면. ViewPanel 을 상속함
{
	private final Rectangle summary = new Rectangle( 40, 76, 560, 262 );   // 결산 상자 위치
	private final Rectangle bookCard = new Rectangle( 40, 356, 560, 76 );   // 레시피 북 카드 위치
	private final Rectangle bookBtn  = new Rectangle( 420, 368, 166, 50 );   // 레시피 북 구매 버튼
	private final Rectangle[] upgradeCards = new Rectangle[ Upgrade.values().length ];   // 업그레이드 카드 3장 위치
	private final Rectangle[] upgradeBtns = new Rectangle[ Upgrade.values().length ];   // 업그레이드 구매 버튼 3개
	private final Rectangle unlockArea = new Rectangle( 630, 76, 610, 110 );   // 술 해금 영역
	private final Rectangle[] unlockBtns = new Rectangle[ 4 ];      // 진, 보드카, 데킬라, 위스키
	private final ArrayList<Ingredient> lockable = new ArrayList<>();   // 해금할 수 있는 술 목록 (럼 제외)
	private final Rectangle nextBtn = new Rectangle( 880, 646, 360, 60 );   // 다음 날 시작 버튼

	// 재고 카드 (화면을 그릴 때마다 해금 상태에 맞춰 다시 계산)
	private final ArrayList<Ingredient> stockItems = new ArrayList<>();   // 재고 칸에 보일 재료 목록 (해금된 것만)
	private final ArrayList<Rectangle> stockBtns = new ArrayList<>();   // 재고 구매 버튼들

	private String toast = "";   // 위쪽에 잠깐 보일 알림 글
	private int toastFrames;   // 알림이 남은 시간

	public ShopPanel( Game game )   // 생성자
	{
		super( game );   // 부모(ViewPanel) 생성자
		for ( int i = 0; i < upgradeCards.length; i++ ) {   // 업그레이드 3종마다
			upgradeCards[ i ] = new Rectangle( 40, 446 + i * 88, 560, 76 );   // 카드를 88픽셀 간격으로 아래로
			upgradeBtns[ i ] = new Rectangle( 420, 446 + i * 88 + 13, 166, 50 );   // 카드 오른쪽에 버튼
		}
		for ( Ingredient ing : Ingredient.bases() )   // 기본 술 중에서
			if ( ing != Ingredient.RUM ) lockable.add( ing );   // 럼이 아니면 해금 목록에 추가
		for ( int i = 0; i < 4; i++ )   // 해금 버튼 4개를
			unlockBtns[ i ] = new Rectangle( 640 + i * 150 + 32, 76 + 62, 108, 36 );   // 가로로 150픽셀 간격으로 배치
	}

	public void enter()   // 결산 화면에 들어올 때 (Game.endDay 가 부름)
	{
		toastFrames = 0;   // 알림 숨기기
	}

	@Override
	public void update()   // 매 프레임
	{
		if ( toastFrames > 0 ) toastFrames--;   // 알림 시간 줄이기
	}

	// 재고 카드 위치 계산 : 4칸씩 줄 맞춤
	private void layoutStock()   // 재고 버튼 위치를 다시 계산하는 메소드 (해금할 때마다 칸이 늘어남)
	{
		GameData d = game.data();   // 게임 데이터
		stockItems.clear();   // 목록 비우기
		stockBtns.clear();   // 버튼 비우기
		for ( Ingredient ing : Ingredient.values() )   // 모든 재료를 보면서
			if ( d.isUnlocked( ing ) ) stockItems.add( ing );   // 해금된 것만 추가
		for ( int i = 0; i < stockItems.size(); i++ ) {   // 재료마다
			int col = i % 4, row = i / 4;   // 4칸씩 줄바꿈 (열, 행)
			stockBtns.add( new Rectangle( 630 + col * 153 + 4, 206 + row * 70 + 30, 140, 32 ) );   // 열/행에 맞는 버튼 위치
		}
	}

	@Override
	public void onClick( Point p )   // 클릭 처리
	{
		GameData d = game.data();   // 게임 데이터

		// 레시피 북
		if ( bookBtn.contains( p ) && !d.recipeBook ) {   // 레시피 북 버튼을 눌렀고 아직 없으면
			if ( d.buyRecipeBook() ) { showToast( "레시피 북 구매!" ); d.save(); }   // 사면 알림 + 저장
			else showToast( "돈 부족" );   // 못 사면 돈 부족
		}
		// 술 해금
		for ( int i = 0; i < lockable.size(); i++ )   // 해금 버튼을 하나씩
			if ( unlockBtns[ i ].contains( p ) ) {   // 눌렀으면
				Ingredient ing = lockable.get( i );   // 그 술
				if ( !d.recipeBook ) showToast( "레시피 북을 먼저 구매하세요!" );   // 레시피 북이 없으면 안내
				else if ( d.isUnlocked( ing ) ) showToast( "이미 해금했어요." );   // 이미 해금했으면 안내
				// 해금되면 알림 + 저장
				else if ( d.unlockSpirit( ing ) ) { showToast( ing.name + " 해금! 내일부터 새 메뉴 주문이 들어와요." ); d.save(); }
				else showToast( "돈 부족" );   // 돈이 모자라면 안내
			}
		// 업그레이드
		Upgrade[] ups = Upgrade.values();   // 업그레이드 3종
		for ( int i = 0; i < ups.length; i++ )   // 하나씩
			if ( upgradeBtns[ i ].contains( p ) ) {   // 그 버튼을 눌렀으면
				if ( d.level( ups[ i ] ) >= ups[ i ].maxLevel ) showToast( "이미 최고 레벨입니다." );   // 최고 레벨이면 안내
				// 사면 알림 + 저장
				else if ( d.buyUpgrade( ups[ i ] ) ) { showToast( ups[ i ].name + " 완료!" ); d.save(); }
				else showToast( "돈 부족" );   // 돈이 모자라면 안내
			}
		// 재고
		layoutStock();   // 재고 버튼 위치 갱신
		for ( int i = 0; i < stockBtns.size(); i++ )   // 재고 버튼을 하나씩
			if ( stockBtns.get( i ).contains( p ) ) {   // 눌렀으면
				Ingredient ing = stockItems.get( i );   // 그 재료
				// 사면 "+10개" 알림 + 저장
				if ( d.buyStock( ing ) ) { showToast( ing.name + " +" + Ingredient.PACK_SIZE + "개" ); d.save(); }
				else showToast( "돈 부족" );   // 돈이 모자라면 안내
			}
		if ( nextBtn.contains( p ) )   // 다음 날 버튼을 눌렀으면
			game.startDay();   // 다음 날 영업 시작
	}

	private void showToast( String s )   // 알림 보여 주기
	{
		toast = s;   // 알림 글 저장
		toastFrames = 100;   // 100프레임 동안 보임
	}

	@Override
	protected void draw( Graphics2D g )   // 화면 그리기
	{
		GameData d = game.data();   // 게임 데이터
		// [이미지] texture/background/shop.png  <- 결산(가게 사무실) 배경 사진 필요 (현재 임시)
		g.drawImage( UI.image( "background/shop.png" ), 0, 0, W, H, null );   // 배경 그림
		// 제목 (endDay 에서 날짜를 이미 +1 했으므로 -1)
		UI.shadow( g, ( d.day - 1 ) + "일차 영업 결산", 40, 54, 32, UI.GOLD );

		drawSummary( g, d );   // 결산 상자

		// ---------- 레시피 북 ----------
		UI.box( g, bookCard );   // 레시피 북 카드
		UI.text( g, "레시피 북", bookCard.x + 16, bookCard.y + 32, 22, UI.GOLD );   // 카드 제목
		UI.text( g, "새 기본 술 해금 가능", bookCard.x + 16, bookCard.y + 62, 16, Color.WHITE );   // 설명
		// 구매 버튼 (있으면 "보유 중")
		UI.button( g, bookBtn, d.recipeBook ? "보유 중" : UI.won( GameData.RECIPE_BOOK_PRICE ), mouse,
		           !d.recipeBook && d.money >= GameData.RECIPE_BOOK_PRICE );   // 없고 돈이 충분할 때만 누를 수 있음

		// ---------- 업그레이드 ----------
		Upgrade[] ups = Upgrade.values();   // 업그레이드 3종
		for ( int i = 0; i < ups.length; i++ ) {   // 하나씩
			Upgrade u = ups[ i ];   // 업그레이드 종류
			Rectangle r = upgradeCards[ i ];   // 카드 위치
			int lv = d.level( u );   // 지금 레벨
			UI.box( g, r );   // 카드 상자
			UI.text( g, u.name, r.x + 16, r.y + 32, 22, UI.GOLD );   // 이름
			UI.text( g, "Lv " + lv + " / " + u.maxLevel, r.x + 230, r.y + 32, 18, UI.CREAM );   // "Lv 2 / 6" 표시
			UI.text( g, u.desc, r.x + 16, r.y + 62, 16, Color.WHITE );   // 설명
			boolean max = lv >= u.maxLevel;   // 최고 레벨인지
			// 버튼 (최고면 MAX, 아니면 다음 레벨 가격)
			UI.button( g, upgradeBtns[ i ], max ? "MAX" : UI.won( u.cost( lv ) ), mouse, !max && d.money >= u.cost( lv ) );
		}

		drawUnlocks( g, d );   // 술 해금 영역
		drawStock( g, d );   // 재고 구매 영역

		UI.button( g, nextBtn, d.day + "일차 영업 시작 ▶", mouse, true );   // 다음 날 버튼
		if ( toastFrames > 0 ) {   // 알림이 남아 있으면
			g.setColor( new Color( 0, 0, 0, 200 ) );   // 반투명 검정
			g.fillRect( 340, 8, 600, 40 );   // 알림 띠
			UI.center( g, toast, W / 2, 36, 20, UI.GOLD );   // 알림 글
		}
	}

	// 오늘 결과 + 공과금
	private void drawSummary( Graphics2D g, GameData d )   // 결산 상자를 그리는 메소드
	{
		UI.box( g, summary );   // 상자
		int x = summary.x + 20, y = summary.y + 34;   // 글 시작 위치
		UI.text( g, "오늘 매출", x, y, 22, Color.WHITE );   // 매출 이름
		UI.text( g, "+" + UI.won( d.todayEarn ), x + 140, y, 22, UI.GOLD );   // 오늘 번 돈

		// 공과금 : 다시 만들기 횟수가 많을수록 늘어난다
		UI.text( g, "수도세 -" + UI.won( d.billWater ) + "    전기세 -" + UI.won( d.billPower )   // 공과금 3가지
		            + "    부가세 -" + UI.won( d.billTax ), x, y + 30, 16, new Color( 255, 170, 160 ) );   // 부가세 (이어서)
		// 다시 만들기 횟수 (공과금이 오르는 이유)
		UI.text( g, "다시 만들기 " + d.todayRemakes + "회", x, y + 54, 15, new Color( 200, 190, 190 ) );

		// 오늘 반응 개수
		UI.text( g, "만족 " + d.todayGood + "   보통 " + d.todayNormal + "   불만 " + d.todayBad, x, y + 88, 18, UI.CREAM );
		// 평판 별과 숫자
		UI.text( g, "평판 " + UI.stars( d.reputation() ) + String.format( "  %.2f / 5.0", d.reputation() ), x + 230, y + 88, 18, UI.GOLD );

		UI.text( g, "가진 돈", x, y + 126, 22, Color.WHITE );   // 가진 돈 이름
		// 가진 돈 (10만 원 미만이면 빨간색)
		UI.text( g, UI.won( d.money ), x + 110, y + 126, 22, d.money < 100_000 ? UI.RED : Color.WHITE );
		// 10억까지 진행 막대
		UI.gauge( g, new Rectangle( x, y + 142, 520, 14 ), d.money / (double) GameData.GOAL, UI.GOLD );
		// 10억까지 몇 % 인지
		UI.text( g, String.format( "10억까지 %.3f%%", 100.0 * Math.max( 0, d.money ) / GameData.GOAL ), x, y + 178, 15, UI.CREAM );
		if ( d.money < 100_000 )   // 돈이 적으면
			UI.text( g, "돈이 마이너스가 되면 파산!", x + 200, y + 178, 15, UI.RED );   // 파산 경고
		if ( d.heroineVisit > 0 && !d.heroineGone )   // 서하가 왔고 아직 떠나지 않았으면
			UI.text( g, "♥ 서하 호감도 " + d.affection + " / 100 )",   // 호감도 표시
			         x, y + 208, 16, UI.PINK );   // 위치와 분홍색
	}

	// 술 해금 (진 / 보드카 / 데킬라 / 위스키)
	private void drawUnlocks( Graphics2D g, GameData d )   // 술 해금 영역을 그리는 메소드
	{
		UI.box( g, unlockArea );   // 상자
		UI.text( g, "술 해금", unlockArea.x + 14, unlockArea.y + 28, 20, UI.GOLD );   // 제목
		if ( !d.recipeBook ) {   // 레시피 북이 없으면
			UI.text( g, "레시피 북으로 새 술을 해금", unlockArea.x + 100, unlockArea.y + 28, 16, UI.PINK );   // 안내 글
		}
		for ( int i = 0; i < lockable.size(); i++ ) {   // 해금할 술을 하나씩
			Ingredient ing = lockable.get( i );   // 그 술
			Rectangle b = unlockBtns[ i ];   // 그 버튼
			// [이미지] texture/bottle/*.png (작게)
			BufferedImage img = UI.image( ing.image );   // 병 그림
			int ih = 60, iw = img.getWidth() * ih / img.getHeight();   // 높이 60 에 맞춘 폭
			Composite old = g.getComposite();   // 원래 투명도 기억
			// 아직 잠겨 있으면 흐리게
			if ( !d.isUnlocked( ing ) ) g.setComposite( AlphaComposite.getInstance( AlphaComposite.SRC_OVER, 0.45f ) );
			g.drawImage( img, b.x - 30, unlockArea.y + 42, iw, ih, null );   // 병 그림
			g.setComposite( old );   // 투명도 원래대로
			UI.text( g, ing.name, b.x, unlockArea.y + 56, 17, Color.WHITE );   // 술 이름
			if ( d.isUnlocked( ing ) )   // 해금했으면
				UI.text( g, "해금 완료", b.x, b.y + 24, 16, UI.GREEN );   // "해금 완료"
			else   // 아니면
				// 해금 가격 버튼 (레시피 북이 있고 돈이 충분해야 누를 수 있음)
				UI.button( g, b, UI.won( ing.unlock ), mouse, d.recipeBook && d.money >= ing.unlock );
		}
	}

	// 재고 구매 카드
	private void drawStock( Graphics2D g, GameData d )   // 재고 구매 영역을 그리는 메소드
	{
		layoutStock();   // 버튼 위치 갱신
		UI.text( g, "재고 구매  (" + Ingredient.PACK_SIZE + "개)", 630, 200, 16, UI.CREAM );   // 제목
		for ( int i = 0; i < stockItems.size(); i++ ) {   // 재료를 하나씩
			Ingredient ing = stockItems.get( i );   // 그 재료
			Rectangle b = stockBtns.get( i );   // 그 버튼
			Rectangle card = new Rectangle( b.x - 4, b.y - 30, 148, 66 );   // 버튼을 감싸는 카드
			g.setColor( new Color( 20, 14, 16, 225 ) );   // 어두운 색
			g.fillRect( card.x, card.y, card.width, card.height );   // 카드 칠하기
			// [이미지] texture/bottle/*.png , texture/mixer/*.png (작게)
			BufferedImage img = UI.image( ing.image );   // 재료 그림
			int ih = 26, iw = img.getWidth() * ih / img.getHeight();   // 높이 26 에 맞춘 폭
			g.drawImage( img, card.x + 4, card.y + 2, iw, ih, null );   // 작은 그림
			UI.text( g, ing.name, card.x + 26, card.y + 20, 14, Color.WHITE );   // 재료 이름
			int st = d.stockOf( ing );   // 지금 재고
			// 재고 수 (5개 미만이면 빨간색)
			UI.text( g, "×" + st, card.x + 108, card.y + 20, 14, st >= 5 ? UI.CREAM : UI.RED );
			UI.button( g, b, UI.won( ing.packPrice ), mouse, d.money >= ing.packPrice );   // 묶음 가격 버튼
		}
	}
}
