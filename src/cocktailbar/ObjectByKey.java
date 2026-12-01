// JAVA 프로그래밍 - https://codereading101.github.io/JAVA/
// 소스파일 - https://github.com/CodeReading101/JAVA/blob/main/src/move/ObjectByKey.java

// [수정 내역] 수업 원본(src/move/ObjectByKey.java)에서 package 줄 한 줄만 바꿨다.
//  - 칵테일 바에서는 손님(Customer)이 이 클래스를 상속받아 x, y 위치와 move( 가로, 세로 ) 이동을 그대로 쓴다.
//    (이동 허용 범위 maxX 를 "앉을 자리"로 정해 두면, 걸어오다가 그 자리에서 저절로 멈춘다)
//  - 방향키 처리(keyPressed/keyReleased)는 손님에게 필요 없어서 쓰지 않지만 원본 그대로 두었다.

package cocktailbar;   // 이 파일이 cocktailbar 패키지에 속한다는 선언

import java.awt.*;   // Image, Graphics 같은 AWT 클래스
import java.awt.event.*;   // 키보드 이벤트(KeyAdapter, KeyEvent) 클래스
import javax.swing.*;   // ImageIcon 같은 Swing 클래스

// 방향키로 이동하는 객체
// 키로 움직이는 물체 (수업 원본). KeyAdapter 를 상속해서 키 입력을 받을 수 있음
public class ObjectByKey extends KeyAdapter
{
	private Image image;   // 물체 그림
	protected int x, y, directionX, directionY;   // 현재 위치(x, y)와 움직이는 방향
	protected int minX, minY, maxX, maxY;   // 움직일 수 있는 범위 (최소/최대 x, y)
	public static final int LEFT = -1, RIGHT = 1, UP = -1, DOWN = 1, STOP = 0, IMGSIZE = 40;   // 방향 상수와 그림 크기

	// 초기화: 이미지, 현재 위치, 이동 허용 범위, 이동 방향을 설정
	// 생성자 : 그림, 시작 위치, 이동 범위를 받음
	public ObjectByKey( String image, int x, int y, int minX, int minY, int maxX, int maxY ) {
		this.image = new ImageIcon( image ).getImage();   // 그림 파일을 읽어서 저장
		this.x = x;   // 시작 x
		this.y = y;   // 시작 y
		this.minX = minX;   // 최소 x
		this.minY = minY;   // 최소 y
		this.maxX = maxX;   // 최대 x
		this.maxY = maxY;   // 최대 y
		this.directionX = STOP;   // 처음엔 가로로 멈춰 있음
		this.directionY = STOP;   // 처음엔 세로로 멈춰 있음
	}

	// 키를 누르면 상하좌우 이동방향 설정
	@Override
	public void keyPressed( KeyEvent event ) {   // 키를 눌렀을 때 자동으로 불리는 메소드
		switch( event.getKeyCode() ) {   // 누른 키 번호로 나눠 처리
		case KeyEvent.VK_ESCAPE:   // ESC 키면
			System.exit(0);   // 프로그램 종료
			break;   // switch 빠져나가기
		case KeyEvent.VK_LEFT: case 'A': case 'a':   // 왼쪽 화살표 / A 키
			directionX = LEFT;   // 왼쪽으로 움직이게
			break;
		case KeyEvent.VK_RIGHT: case 'D': case 'd':   // 오른쪽 화살표 / D 키
			directionX = RIGHT;   // 오른쪽으로
			break;
		case KeyEvent.VK_UP: case 'W': case 'w':   // 위쪽 화살표 / W 키
			directionY = UP;   // 위로
			break;
		case KeyEvent.VK_DOWN: case 'S': case 's':   // 아래쪽 화살표 / S 키
			directionY = DOWN;   // 아래로
			break;
		}
	}

	// 키를 해제하면 이동방향 해제
	@Override
	public void keyReleased( KeyEvent event ) {   // 키를 뗐을 때 자동으로 불리는 메소드
		switch( event.getKeyCode() ) {   // 뗀 키 번호로 나눠 처리
		case KeyEvent.VK_LEFT: case 'A': case 'a':   // 왼쪽 키를 떼거나
		case KeyEvent.VK_RIGHT: case 'D': case 'd':   // 오른쪽 키를 떼면
			directionX = STOP;   // 가로 이동 멈춤
			break;
		case KeyEvent.VK_UP: case 'W': case 'w':   // 위 키를 떼거나
		case KeyEvent.VK_DOWN: case 'S': case 's':   // 아래 키를 떼면
			directionY = STOP;   // 세로 이동 멈춤
			break;
		}
	}

	// 이동 허용 범위내에서만 객체 이동
	public void move() {   // 지금 방향대로 한 칸 움직이기
		move( directionX, directionY );   // 아래 move(dx, dy) 를 부름 (메소드 오버로딩)
	}
	public void move( int directionX, int directionY ) {   // 정해 준 만큼 움직이기
		this.x += directionX;   // x 이동
		this.y += directionY;   // y 이동
		this.x = ( this.x <= minX ) ? minX : this.x;   // 최소 x 보다 작아지면 최소 x 로 막음
		this.y = ( this.y <= minY ) ? minY : this.y;   // 최소 y 보다 작아지면 최소 y 로 막음
		this.x = ( this.x >= maxX ) ? maxX : this.x;   // 최대 x 를 넘으면 최대 x 로 막음 (손님은 여기서 자리에 멈춤)
		this.y = ( this.y >= maxY ) ? maxY : this.y;   // 최대 y 를 넘으면 최대 y 로 막음
	}

	// 현재 위치에 객체를 출력
	public void paint( Graphics g ) {   // 물체 그리기
		g.drawImage( image, x, y, IMGSIZE, IMGSIZE, null );   // 현재 위치에 40x40 크기로 그림
	}

	public int directionX() {   // 가로 방향 돌려주기
		return directionX;   // 가로 방향 값
	}

	public int directionY() {   // 세로 방향 돌려주기
		return directionY;   // 세로 방향 값
	}

	public int backgroundWidth(){   // 이동 범위 오른쪽 끝 돌려주기
		return maxX;   // 최대 x
	}

	public int backgroundHeight(){   // 이동 범위 아래쪽 끝 돌려주기
		return maxY;   // 최대 y
	}
}


