// JAVA 프로그래밍 - https://codereading101.github.io/JAVA/
// 소스파일 - https://github.com/CodeReading101/JAVA/blob/main/Chapter15/BulletDodgeGameMain.java
//
// [수정 내역] 수업 원본 BulletDodgeGameMain(이미지 경로/화면 크기 정하기 -> 프레임에 패널 끼우기 -> 실행)을
//            칵테일 바 게임 "오늘도, 한 잔" 의 메인으로 고쳐 썼다.
//  [수정] import, 클래스 이름, 이미지 경로, 화면 크기, 패널을 만드는 줄, 프레임 제목
//  [추가] 화면 전환 효과(GlassPane), 전체 화면, panel.start()
//  패널(Game) 안에 화면 7개가 카드처럼 들어 있고, 화면 전환/하루 진행 같은 게임 흐름도 Game 이 맡는다.
//  ESC 를 누르면 언제든 끌 수 있다.

import java.awt.*;
import javax.swing.*;
import cocktailbar.*;

public class CocktailBarGameMain
{
	public static void main( String[] args )
	{
		final String imagePath = "/texture/";      // 그림 폴더 (src/texture, 클래스패스 기준이라 C:/D: 어디든 동작)
		final int WIDTH = 1280;                      // 게임 화면 기준 크기 (모니터에 맞게 자동 확대)
		final int HEIGHT= 720;

		// 프레임에 패널을 끼우고 실행 준비 완료
		Game panel = new Game( imagePath, WIDTH, HEIGHT );
		JFrame frame = new JFrame ( "오늘도, 한 잔" );
		frame.getContentPane().add( panel );
		frame.setGlassPane( panel.transition );      // 모든 화면 위에 덮이는 화면 전환(커튼) 효과
		frame.setUndecorated( true );                // 창 테두리를 없애고
		frame.setDefaultCloseOperation( JFrame.EXIT_ON_CLOSE );
		frame.pack();
		frame.setBounds( new Rectangle( Toolkit.getDefaultToolkit().getScreenSize() ) );   // 모니터 크기만큼 꽉 채운다
		frame.setVisible( true );
		panel.start();                               // 시작 화면부터 게임 시작
	}
}
