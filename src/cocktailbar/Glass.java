package cocktailbar;

// ===================================================================
//  잔 5종류 (18장 열거형)
// ===================================================================
//  흔들기가 끝나면 이 5개 중 하나를 골라서 따른다.
//  - file : 술 그림 파일 이름의 뒷부분 (예 : GinTonic_highball.png)
//           다른 컴퓨터에서 압축을 풀어도 깨지지 않도록 파일 이름은 영어로만 지었다
public enum Glass
{
	HIGHBALL ( "하이볼 잔",   "highball" ),
	MARTINI  ( "마티니 잔",   "martini" ),
	HURRICANE( "허리케인 잔", "hurricane" ),
	FLUTE    ( "플루트 잔",   "flute" ),
	ROCKS    ( "위스키 잔",   "rocks" );

	public final String name;
	public final String file;

	Glass( String name, String file )
	{
		this.name = name;
		this.file = file;
	}

	// [이미지] texture/glass/<모양>.png  <- 빈 잔 사진 필요 (현재 임시 도트, 100x100)
	public String emptyImage()
	{
		return "glass/" + file + ".png";
	}
}
