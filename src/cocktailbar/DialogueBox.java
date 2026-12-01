package cocktailbar;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;

// ===================================================================
//  대화창 (모든 대사 공용)
// ===================================================================
//  - 화면 아래쪽 보라색 대화창 그림, 왼쪽 위 칵테일 이름표에 말하는 사람 이름
//  - 주인공 / 서하가 말할 때는 이름표 위에 얼굴이 나온다
//  - 글자가 한 글자씩 타자 치듯 나온다. 클릭하면 바로 다 보인다.
public class DialogueBox
{
	// [이미지] texture/ui/dialogue.png  (사용자가 준 대화창 그림, 1080 x 255)
	public static final Rectangle BOX = new Rectangle( 100, 455, 1080, 255 );

	// 주인공 이름 : 대사 앞의 "나|" 는 이 이름으로 이름표에 표시된다 (이름 입력 화면에서 정함)
	public static String heroName = "나";

	private String name = "";
	private String text = "";
	private String portrait;         // 초상화 그림 경로 (없으면 null)
	private double shown;            // 지금까지 보여 준 글자 수
	private int tick;

	// 새 대사 보여 주기
	public void say( String name, String portrait, String text )
	{
		this.name = name;
		this.portrait = portrait;
		this.text = text;
		this.shown = 0;
	}

	// "서하|안녕하세요" 같은 대사 한 줄을 읽어서 보여 주기
	//  [이미지] texture/heroine/heroine_portrait.png  (사용자가 준 서하 얼굴)
	//  [이미지] texture/hero/hero_portrait.png        (사용자가 준 주인공 얼굴)
	public void sayLine( String line )
	{
		int bar = line.indexOf( '|' );
		String who = bar < 0 ? "" : line.substring( 0, bar );
		String what = bar < 0 ? line : line.substring( bar + 1 );
		String pic = null;
		if ( who.equals( "서하" ) ) pic = "heroine/heroine_portrait.png";
		else if ( who.equals( "나" ) ) {
			pic = "hero/hero_portrait.png";
			who = heroName;
		}
		say( who, pic, what );
	}

	public void update()      { shown += 0.8; tick++; }      // 한 프레임에 0.8 글자씩
	public boolean isDone()   { return shown >= text.length(); }
	public void finish()      { shown = text.length(); }

	public void draw( Graphics2D g )
	{
		Rectangle r = BOX;

		// 얼굴 (이름표 위에, 아랫부분은 대화창 뒤로 살짝 숨는다)
		if ( portrait != null ) {
			BufferedImage img = UI.image( portrait );
			g.drawImage( img, r.x + 30, r.y + 24 - img.getHeight(), null );
		}

		// 대화창 그림
		g.drawImage( UI.image( "ui/dialogue.png" ), r.x, r.y, null );

		// 이름표 (칵테일 아이콘 오른쪽)
		if ( !name.isEmpty() )
			UI.text( g, name, r.x + 116, r.y + 41, 22, new Color( 236, 222, 255 ) );

		// 대사 (지금까지 나온 글자만)
		//  [최적화] 전체 대사를 한 번만 줄바꿈해 두고(UI.wrap 이 기억), 나온 글자 수만큼만 잘라서 그린다
		int textWidth = r.width - 100;
		ArrayList<String> lines = UI.wrap( g, text, 26, textWidth );
		int left = (int) Math.min( text.length(), shown );
		int y = r.y + 92;
		for ( String line : lines ) {
			if ( left <= 0 ) break;
			UI.text( g, line.substring( 0, Math.min( line.length(), left ) ), r.x + 45, y, 26, UI.CREAM );
			left -= line.length();
			y += 38;
		}

		// 다 나왔으면 깜빡이는 ▼ 표시 (클릭하라는 뜻)
		if ( isDone() && ( tick / 20 ) % 2 == 0 )
			UI.text( g, "▼", r.x + r.width - 70, r.y + r.height - 36, 20, UI.CREAM );
	}
}
