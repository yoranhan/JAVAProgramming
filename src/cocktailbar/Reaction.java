package cocktailbar;   // 이 파일이 cocktailbar 패키지에 속한다는 선언

// ===================================================================
//  손님 반응 3가지 (18장 열거형)
// ===================================================================
//  - rating : 평판에 들어가는 점수 (평판 = 모든 점수의 평균, 최대 5.0)
//  - image  : 손님 머리 위에 뜨는 말풍선 그림
public enum Reaction   // 손님 반응 열거형 (만족 / 보통 / 불만 세 가지만 존재)
{
	GOOD  ( "만족", 5, "ui/reaction_good.png"   ),   // [이미지] <- 만족 말풍선 사진 필요 (현재 임시)
	NORMAL( "보통", 3, "ui/reaction_normal.png" ),   // [이미지] <- 보통 말풍선 사진 필요 (현재 임시)
	BAD   ( "불만", 1, "ui/reaction_bad.png"    );   // [이미지] <- 불만 말풍선 사진 필요 (현재 임시)

	public final String name;   // 화면에 보일 반응 이름
	public final int rating;   // 평판에 더해질 점수 (5 / 3 / 1)
	public final String image;   // 말풍선 그림 경로

	Reaction( String name, int rating, String image )   // 열거형 생성자 (값 3개를 받아 저장함)
	{
		this.name = name;   // 이름 저장
		this.rating = rating;   // 점수 저장
		this.image = image;   // 그림 경로 저장
	}
}
