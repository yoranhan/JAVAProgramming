package cocktailbar;

// ===================================================================
//  가게 업그레이드 3종 (18장 열거형)
// ===================================================================
//  하루가 끝나면 결산 화면에서 돈을 내고 올릴 수 있다.
//  가격은 레벨이 오를수록 비싸진다 : 기본가격 × (배수 ^ 현재레벨)
//  (제조 시간은 30초로 고정이라 "시간 늘리기" 업그레이드는 없앴다)
//
//  [밸런스] 10억 목표 기준으로 시뮬레이션해서 정한 숫자
//   - 거의 실수 없이 하면 약 78일, 잘하면 약 93일, 보통이면 130일 안팎
//   - "메뉴 고급화"가 돈을 버는 핵심, "좌석 확장"은 초반에 효율이 좋다
public enum Upgrade
{
	SEAT ( "좌석 확장",        "하루 손님 +1명 (최대 10명)", 6,  300000, 2.2 ),
	PRICE( "메뉴 고급화",      "칵테일 가격 ×1.45",         25, 150000, 1.85 ),
	TIP  ( "분위기 업그레이드", "만족한 손님 팁 +10%",       10, 200000, 1.9 );

	public final String name;
	public final String desc;
	public final int maxLevel;
	private final long baseCost;
	private final double growth;

	Upgrade( String name, String desc, int maxLevel, long baseCost, double growth )
	{
		this.name = name;
		this.desc = desc;
		this.maxLevel = maxLevel;
		this.baseCost = baseCost;
		this.growth = growth;
	}

	// level 에서 다음 레벨로 올리는 가격 (천 원 단위로 반올림)
	public long cost( int level )
	{
		return Math.round( baseCost * Math.pow( growth, level ) / 1000.0 ) * 1000;
	}
}
