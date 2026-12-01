package cocktailbar;

// ===================================================================
//  손님 반응 3가지 (18장 열거형)
// ===================================================================
//  - rating : 평판에 들어가는 점수 (평판 = 모든 점수의 평균, 최대 5.0)
//  - image  : 손님 머리 위에 뜨는 말풍선 그림
public enum Reaction
{
	GOOD  ( "만족", 5, "ui/reaction_good.png"   ),   // [이미지] <- 만족 말풍선 사진 필요 (현재 임시)
	NORMAL( "보통", 3, "ui/reaction_normal.png" ),   // [이미지] <- 보통 말풍선 사진 필요 (현재 임시)
	BAD   ( "불만", 1, "ui/reaction_bad.png"    );   // [이미지] <- 불만 말풍선 사진 필요 (현재 임시)

	public final String name;
	public final int rating;
	public final String image;

	Reaction( String name, int rating, String image )
	{
		this.name = name;
		this.rating = rating;
		this.image = image;
	}
}
