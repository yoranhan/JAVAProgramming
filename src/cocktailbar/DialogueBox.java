package cocktailbar;   // 이 파일이 cocktailbar 패키지에 속한다는 선언

import java.awt.*;   // Rectangle, Color, Graphics2D 같은 AWT 클래스
import java.awt.image.BufferedImage;   // 그림 한 장(BufferedImage)
import java.util.ArrayList;   // 목록(ArrayList)

// ===================================================================
//  대화창 (모든 대사 공용)
// ===================================================================
//  - 화면 아래쪽 보라색 대화창 그림, 왼쪽 위 칵테일 이름표에 말하는 사람 이름
//  - 주인공 / 서하가 말할 때는 이름표 위에 얼굴이 나온다
//  - 글자가 한 글자씩 타자 치듯 나온다. 클릭하면 바로 다 보인다.
public class DialogueBox   // 대화창 클래스 (모든 대사에 공용)
{
	// [이미지] texture/ui/dialogue.png  (사용자가 준 대화창 그림, 1080 x 255)
	// 대화창 위치와 크기 (그림과 같은 1080 x 255)
	public static final Rectangle BOX = new Rectangle( 100, 455, 1080, 255 );

	// 주인공 이름 : 대사 앞의 "나|" 는 이 이름으로 이름표에 표시된다 (이름 입력 화면에서 정함)
	public static String heroName = "나";   // 주인공 이름 (static 이라 모든 대화창이 같이 씀. 이름 입력 후 바뀜)

	private String name = "";   // 이름표에 보일 이름
	private String text = "";   // 대사 전체
	private String portrait;         // 초상화 그림 경로 (없으면 null)
	private double shown;            // 지금까지 보여 준 글자 수
	private int tick;   // ▼ 깜빡임에 쓰는 시계

	// 새 대사 보여 주기
	public void say( String name, String portrait, String text )   // 새 대사를 보여 주는 메소드
	{
		this.name = name;   // 이름 저장
		this.portrait = portrait;   // 얼굴 그림 저장
		this.text = text;   // 대사 저장
		this.shown = 0;   // 보여 준 글자 수를 0 으로 (처음부터 타자 효과)
	}

	// "서하|안녕하세요" 같은 대사 한 줄을 읽어서 보여 주기
	//  [이미지] texture/heroine/heroine_portrait.png  (사용자가 준 서하 얼굴)
	//  [이미지] texture/hero/hero_portrait.png        (사용자가 준 주인공 얼굴)
	public void sayLine( String line )   // "서하|안녕하세요" 한 줄을 이름과 대사로 나눠 보여 줌
	{
		int bar = line.indexOf( '|' );   // | 위치 (없으면 -1)
		String who = bar < 0 ? "" : line.substring( 0, bar );   // | 앞부분 = 말하는 사람 (없으면 빈 이름)
		String what = bar < 0 ? line : line.substring( bar + 1 );   // | 뒷부분 = 대사 (없으면 줄 전체)
		String pic = null;   // 얼굴 그림 (기본은 없음)
		if ( who.equals( "서하" ) ) pic = "heroine/heroine_portrait.png";   // 서하면 서하 얼굴
		else if ( who.equals( "나" ) ) {   // "나" 면
			pic = "hero/hero_portrait.png";   // 주인공 얼굴
			who = heroName;   // 이름표에는 입력한 주인공 이름
		}
		say( who, pic, what );   // 위에서 정리한 값으로 대사 시작
	}

	public void update()      { shown += 0.8; tick++; }      // 한 프레임에 0.8 글자씩
	public boolean isDone()   { return shown >= text.length(); }   // 대사가 다 나왔는지
	public void finish()      { shown = text.length(); }   // 대사를 바로 끝까지 보여 줌 (클릭했을 때)

	public void draw( Graphics2D g )   // 대화창 그리기
	{
		Rectangle r = BOX;   // 대화창 위치

		// 얼굴 (이름표 위에, 아랫부분은 대화창 뒤로 살짝 숨는다)
		if ( portrait != null ) {   // 얼굴이 있으면
			BufferedImage img = UI.image( portrait );   // 얼굴 그림을 가져와서
			// 대화창보다 먼저 그려서 아랫부분이 창 뒤로 숨게 함
			g.drawImage( img, r.x + 30, r.y + 24 - img.getHeight(), null );
		}

		// 대화창 그림
		g.drawImage( UI.image( "ui/dialogue.png" ), r.x, r.y, null );   // 대화창 그림

		// 이름표 (칵테일 아이콘 오른쪽)
		if ( !name.isEmpty() )   // 이름이 있으면
			UI.text( g, name, r.x + 116, r.y + 41, 22, new Color( 236, 222, 255 ) );   // 이름표 자리에 이름

		// 대사 (지금까지 나온 글자만)
		//  [최적화] 전체 대사를 한 번만 줄바꿈해 두고(UI.wrap 이 기억), 나온 글자 수만큼만 잘라서 그린다
		int textWidth = r.width - 100;   // 대사가 들어갈 폭
		// 대사 전체를 폭에 맞게 여러 줄로 나눔 (결과는 기억해 둠)
		ArrayList<String> lines = UI.wrap( g, text, 26, textWidth );
		int left = (int) Math.min( text.length(), shown );   // 지금 보여 줄 남은 글자 수
		int y = r.y + 92;   // 첫 줄 y 위치
		for ( String line : lines ) {   // 줄을 하나씩
			if ( left <= 0 ) break;   // 보여 줄 글자가 없으면 멈춤
			// 남은 글자 수만큼만 잘라서 그림
			UI.text( g, line.substring( 0, Math.min( line.length(), left ) ), r.x + 45, y, 26, UI.CREAM );
			left -= line.length();   // 그린 만큼 빼기
			y += 38;   // 다음 줄로
		}

		// 다 나왔으면 깜빡이는 ▼ 표시 (클릭하라는 뜻)
		if ( isDone() && ( tick / 20 ) % 2 == 0 )   // 대사가 다 나왔고 20프레임마다 번갈아
			UI.text( g, "▼", r.x + r.width - 70, r.y + r.height - 36, 20, UI.CREAM );   // ▼ 표시 (클릭하라는 뜻)
	}
}
