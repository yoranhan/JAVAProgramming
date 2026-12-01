package cocktailbar;   // 이 파일이 cocktailbar 패키지에 속한다는 선언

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
public enum Upgrade   // 가게 업그레이드 열거형 (3가지)
{
	// 좌석 확장 : 이름, 설명, 최고 레벨 6, 기본 가격 30만 원, 레벨마다 가격 ×2.2
	SEAT ( "좌석 확장",        "하루 손님 +1명 (최대 10명)", 6,  300000, 2.2 ),
	// 메뉴 고급화 : 최고 레벨 25, 기본 가격 15만 원, 레벨마다 가격 ×1.85
	PRICE( "메뉴 고급화",      "칵테일 가격 ×1.45",         25, 150000, 1.85 ),
	// 분위기 업그레이드 : 최고 레벨 10, 기본 가격 20만 원, 레벨마다 가격 ×1.9
	TIP  ( "분위기 업그레이드", "만족한 손님 팁 +10%",       10, 200000, 1.9 );

	public final String name;   // 업그레이드 이름
	public final String desc;   // 설명 (결산 화면에 표시)
	public final int maxLevel;   // 최고 레벨
	private final long baseCost;   // 처음 살 때 가격
	private final double growth;   // 레벨이 오를 때마다 가격에 곱하는 수

	Upgrade( String name, String desc, int maxLevel, long baseCost, double growth )   // 열거형 생성자
	{
		this.name = name;   // 이름 저장
		this.desc = desc;   // 설명 저장
		this.maxLevel = maxLevel;   // 최고 레벨 저장
		this.baseCost = baseCost;   // 기본 가격 저장
		this.growth = growth;   // 가격 배수 저장
	}

	// level 에서 다음 레벨로 올리는 가격 (천 원 단위로 반올림)
	public long cost( int level )   // 지금 레벨에서 다음 레벨로 올리는 가격을 계산하는 메소드
	{
		// 기본 가격 × 배수^레벨 을 천 원 단위로 반올림함
		return Math.round( baseCost * Math.pow( growth, level ) / 1000.0 ) * 1000;
	}
}
