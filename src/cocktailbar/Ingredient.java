package cocktailbar;

import java.awt.Color;
import java.util.ArrayList;

// ===================================================================
//  재료 (18장 열거형)
// ===================================================================
//  기본 술 5가지 : 진, 럼, 보드카, 데킬라, 위스키  (제조 화면의 큰 칸 5개)
//  부재료 17가지 : 토닉, 레몬즙, 시럽 ... (제조 화면 위쪽 선반)
//
//  각 재료가 가진 정보
//   - name     : 화면에 보이는 한글 이름
//   - image    : 그림 파일 경로 (texture 아래)
//   - base     : 기본 술이면 true
//   - packPrice: 상점에서 10개 묶음을 살 때 가격
//   - start    : 게임 시작 때 가지고 있는 재고 개수
//   - unlock   : (기본 술만) 해금 가격. 처음엔 럼만 열려 있고, 레시피 북을 산 뒤 결산 화면에서 해금한다
//   - color    : 셰이커 안에서 보이는 액체 색
public enum Ingredient
{
	// ---- 기본 술 5종 ----  [이미지] texture/bottle/*.png  (사용자가 준 술병 그림)
	//                                                     묶음가격 시작재고 해금가격
	GIN     ( "진",     "bottle/gin.png",     true, 20000, 0,  250_000,   new Color( 215, 235, 245 ) ),
	RUM     ( "럼",     "bottle/rum.png",     true, 20000, 14, 0,         new Color( 190, 120, 60 ) ),   // 처음부터 열림
	VODKA   ( "보드카", "bottle/vodka.png",   true, 20000, 0,  900_000,   new Color( 235, 240, 250 ) ),
	TEQUILA ( "데킬라", "bottle/tequila.png", true, 20000, 0,  500_000,   new Color( 240, 210, 120 ) ),
	WHISKY  ( "위스키", "bottle/whisky.png",  true, 24000, 0,  1_500_000, new Color( 205, 125, 45 ) ),

	// ---- 부재료 ----  [이미지] texture/mixer/*.png  <- 각 부재료(캔/병/과일) 사진 필요 (현재 임시 도트)
	TONIC       ( "토닉워터", "mixer/tonic.png",        false, 8000,  10, new Color( 225, 240, 250 ) ),
	SODA        ( "소다수",   "mixer/soda.png",         false, 8000,  10, new Color( 210, 235, 255 ) ),
	COLA        ( "콜라",     "mixer/cola.png",         false, 8000,  10, new Color( 90, 50, 30 ) ),
	LEMON       ( "레몬즙",   "mixer/lemon.png",        false, 8000,  10, new Color( 250, 235, 110 ) ),
	LIME        ( "라임즙",   "mixer/lime.png",         false, 8000,  12, new Color( 160, 215, 90 ) ),
	SYRUP       ( "시럽",     "mixer/syrup.png",        false, 6000,  12, new Color( 245, 240, 225 ) ),
	MINT        ( "민트",     "mixer/mint.png",         false, 6000,  8,  new Color( 90, 180, 100 ) ),
	CRANBERRY   ( "크랜베리", "mixer/cranberry.png",    false, 9000,  8,  new Color( 200, 40, 70 ) ),
	ORANGE      ( "오렌지",   "mixer/orange.png",       false, 9000,  8,  new Color( 250, 165, 50 ) ),
	GRENADINE   ( "그레나딘", "mixer/grenadine.png",    false, 12000, 6,  new Color( 210, 30, 60 ) ),
	BLUE_CURACAO( "블루큐라소","mixer/blue_curacao.png", false, 15000, 6,  new Color( 50, 130, 235 ) ),
	COFFEE      ( "커피술",   "mixer/coffee.png",       false, 15000, 6,  new Color( 70, 40, 28 ) ),
	PINEAPPLE   ( "파인애플", "mixer/pineapple.png",    false, 9000,  8,  new Color( 250, 225, 90 ) ),
	COCONUT     ( "코코넛",   "mixer/coconut.png",      false, 9000,  6,  new Color( 250, 250, 240 ) ),
	AMARETTO    ( "아마레토", "mixer/amaretto.png",     false, 15000, 6,  new Color( 180, 100, 45 ) ),
	RED_WINE    ( "레드와인", "mixer/red_wine.png",     false, 15000, 6,  new Color( 130, 25, 45 ) ),
	APEROL      ( "아페롤",   "mixer/aperol.png",       false, 15000, 6,  new Color( 240, 100, 45 ) );

	public static final int PACK_SIZE = 10;   // 상점에서 한 번 사면 10개(10잔 분량)씩 늘어난다

	public final String name;
	public final String image;
	public final boolean base;
	public final int packPrice;
	public final int start;
	public final long unlock;
	public final Color color;

	// 기본 술용 생성자 (해금 가격 있음)
	Ingredient( String name, String image, boolean base, int packPrice, int start, long unlock, Color color )
	{
		this.name = name;
		this.image = image;
		this.base = base;
		this.packPrice = packPrice;
		this.start = start;
		this.unlock = unlock;
		this.color = color;
	}

	// 부재료용 생성자 (처음부터 열려 있으므로 해금 가격 0)
	Ingredient( String name, String image, boolean base, int packPrice, int start, Color color )
	{
		this( name, image, base, packPrice, start, 0, color );
	}

	// 기본 술만 골라서 목록으로
	public static ArrayList<Ingredient> bases()
	{
		ArrayList<Ingredient> list = new ArrayList<>();
		for ( Ingredient i : values() )
			if ( i.base )
				list.add( i );
		return list;
	}

	// 부재료만 골라서 목록으로 (제조 화면 위쪽 선반에 순서대로 놓는다)
	public static ArrayList<Ingredient> mixers()
	{
		ArrayList<Ingredient> list = new ArrayList<>();
		for ( Ingredient i : values() )
			if ( !i.base )
				list.add( i );
		return list;
	}
}
