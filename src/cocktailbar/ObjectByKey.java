// JAVA 프로그래밍 - https://codereading101.github.io/JAVA/
// 소스파일 - https://github.com/CodeReading101/JAVA/blob/main/src/move/ObjectByKey.java

// [수정 내역] 수업 원본(src/move/ObjectByKey.java)에서 package 줄 한 줄만 바꿨다.
//  - 칵테일 바에서는 손님(Customer)이 이 클래스를 상속받아 x, y 위치와 move( 가로, 세로 ) 이동을 그대로 쓴다.
//    (이동 허용 범위 maxX 를 "앉을 자리"로 정해 두면, 걸어오다가 그 자리에서 저절로 멈춘다)
//  - 방향키 처리(keyPressed/keyReleased)는 손님에게 필요 없어서 쓰지 않지만 원본 그대로 두었다.

package cocktailbar;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;

// 방향키로 이동하는 객체
public class ObjectByKey extends KeyAdapter
{
	private Image image;
	protected int x, y, directionX, directionY;
	protected int minX, minY, maxX, maxY;
	public static final int LEFT = -1, RIGHT = 1, UP = -1, DOWN = 1, STOP = 0, IMGSIZE = 40;

	// 초기화: 이미지, 현재 위치, 이동 허용 범위, 이동 방향을 설정
	public ObjectByKey( String image, int x, int y, int minX, int minY, int maxX, int maxY ) {
		this.image = new ImageIcon( image ).getImage();
		this.x = x;
		this.y = y;
		this.minX = minX;
		this.minY = minY;
		this.maxX = maxX;
		this.maxY = maxY;
		this.directionX = STOP;
		this.directionY = STOP;
	}

	// 키를 누르면 상하좌우 이동방향 설정
	@Override
	public void keyPressed( KeyEvent event ) {
		switch( event.getKeyCode() ) {
		case KeyEvent.VK_ESCAPE:
			System.exit(0);
			break;
		case KeyEvent.VK_LEFT: case 'A': case 'a':
			directionX = LEFT;
			break;
		case KeyEvent.VK_RIGHT: case 'D': case 'd':
			directionX = RIGHT;
			break;
		case KeyEvent.VK_UP: case 'W': case 'w':
			directionY = UP;
			break;
		case KeyEvent.VK_DOWN: case 'S': case 's':
			directionY = DOWN;
			break;
		}
	}

	// 키를 해제하면 이동방향 해제
	@Override
	public void keyReleased( KeyEvent event ) {
		switch( event.getKeyCode() ) {
		case KeyEvent.VK_LEFT: case 'A': case 'a':
		case KeyEvent.VK_RIGHT: case 'D': case 'd':
			directionX = STOP;
			break;
		case KeyEvent.VK_UP: case 'W': case 'w':
		case KeyEvent.VK_DOWN: case 'S': case 's':
			directionY = STOP;
			break;
		}
	}

	// 이동 허용 범위내에서만 객체 이동
	public void move() {
		move( directionX, directionY );
	}
	public void move( int directionX, int directionY ) {
		this.x += directionX;
		this.y += directionY;
		this.x = ( this.x <= minX ) ? minX : this.x;
		this.y = ( this.y <= minY ) ? minY : this.y;
		this.x = ( this.x >= maxX ) ? maxX : this.x;
		this.y = ( this.y >= maxY ) ? maxY : this.y;
	}

	// 현재 위치에 객체를 출력
	public void paint( Graphics g ) {
		g.drawImage( image, x, y, IMGSIZE, IMGSIZE, null );
	}

	public int directionX() {
		return directionX;
	}

	public int directionY() {
		return directionY;
	}

	public int backgroundWidth(){
		return maxX;
	}

	public int backgroundHeight(){
		return maxY;
	}
}


