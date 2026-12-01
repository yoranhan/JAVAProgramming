package cocktailbar;   // 이 파일이 cocktailbar 패키지에 속한다는 선언

// ===================================================================
//  잔 5종류 (18장 열거형)
// ===================================================================
//  흔들기가 끝나면 이 5개 중 하나를 골라서 따른다.
//  - file : 술 그림 파일 이름의 뒷부분 (예 : GinTonic_highball.png)
//           다른 컴퓨터에서 압축을 풀어도 깨지지 않도록 파일 이름은 영어로만 지었다
public enum Glass   // 잔 종류 열거형 (5가지)
{
	HIGHBALL ( "하이볼 잔",   "highball" ),   // 하이볼 잔 : 화면 이름, 그림 파일 이름
	MARTINI  ( "마티니 잔",   "martini" ),   // 마티니 잔
	HURRICANE( "허리케인 잔", "hurricane" ),   // 허리케인 잔
	FLUTE    ( "플루트 잔",   "flute" ),   // 플루트 잔
	ROCKS    ( "위스키 잔",   "rocks" );   // 위스키(록) 잔

	public final String name;   // 화면에 보일 잔 이름
	public final String file;   // 그림 파일 이름 (확장자 없이)

	Glass( String name, String file )   // 열거형 생성자
	{
		this.name = name;   // 이름 저장
		this.file = file;   // 파일 이름 저장
	}

	// [이미지] texture/glass/<모양>.png  <- 빈 잔 사진 필요 (현재 임시 도트, 100x100)
	public String emptyImage()   // 빈 잔 그림 경로를 돌려주는 메소드
	{
		return "glass/" + file + ".png";   // "glass/highball.png" 처럼 경로를 만들어 돌려줌
	}
}
