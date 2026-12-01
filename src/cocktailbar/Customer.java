package cocktailbar;

import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.util.Random;

// ===================================================================
//  손님 한 명  (수업 원본 ObjectByKey 를 상속)
// ===================================================================
//  ObjectByKey 에서 물려받은 것 : x, y 위치 / minX~maxX 이동 허용 범위 / move( 가로, 세로 )
//   -> maxX 를 "앉을 자리(640)"로 정해 두고 move( 6, 0 ) 을 반복하면,
//      원본 move 가 x 를 maxX 에서 더 못 가게 막아 주므로 자리에 도착하면 저절로 멈춘다.
//   -> 나갈 때는 maxX 를 화면 밖으로 넓혀서 오른쪽으로 걸어 나간다.
//  이 클래스에서 새로 만든 것 : 손님 종류(Type), 주문, 남은 시간, 걷기 그림/통통 튀는 연출(paint)
public class Customer extends ObjectByKey
{
	// 손님 종류 (18장 열거형). 손님 한 명당 그림 3장 : 걷기1, 걷기2 (번갈아 보여서 뚜벅뚜벅), 정면(앉았을 때)
	//  [이미지] texture/customer/<종류>_walk1.png / _walk2.png / _front.png  <- 손님 사진 필요 (현재 임시)
	//  [이미지] texture/heroine/heroine_front.png (사용자가 준 그림), heroine_walk1/2.png <- 여주인공 걷는 사진 필요
	public enum Type
	{
		OFFICE  ( "직장인", "customer/office_" ),
		STUDENT ( "대학생", "customer/student_" ),
		OLDMAN  ( "노신사", "customer/oldman_" ),
		TRAVELER( "여행객", "customer/traveler_" ),
		MYSTERY ( "수상한 손님", "customer/mystery_" ),   // 변칙 손님 : 기분 주문 + 10~30초 + 보너스
		HEROINE ( "서하",   "heroine/heroine_" );        // 여주인공

		public final String name;
		private final String prefix;

		Type( String name, String prefix ) { this.name = name; this.prefix = prefix; }

		public String walk1() { return prefix + "walk1.png"; }
		public String walk2() { return prefix + "walk2.png"; }
		public String front() { return prefix + "front.png"; }

		// 일반 손님 중 하나를 무작위로 (수상한 손님, 여주인공은 제외)
		public static Type random( Random rand )
		{
			Type[] normal = { OFFICE, STUDENT, OLDMAN, TRAVELER };
			return normal[ rand.nextInt( normal.length ) ];
		}
	}

	public enum State { WALK_IN, SEATED, LEAVING }

	public static final int SEAT_X = 640;      // 앉는 자리 (화면 가운데) = 원본의 이동 허용 범위 maxX
	public static final int TOP_Y = 230;       // 그림의 머리 꼭대기 y (카운터 높이 547 아래 하반신은 가려진다)
	private static final int SPEED = 6;        // 걷는 속도 (프레임당 픽셀)

	public final Type type;
	public State state = State.WALK_IN;
	public Order order;
	public double timeLeft;                    // 남은 시간(초)
	private int frame;                         // 걸음 애니메이션용 프레임 수

	public Customer( Type type )
	{
		// ObjectByKey( 그림, 시작 x, 시작 y, minX, minY, maxX, maxY )
		super( type.front(), -120, TOP_Y, -200, TOP_Y, SEAT_X, TOP_Y );
		this.type = type;
	}

	public boolean isHeroine() { return type == Type.HEROINE; }

	// 걷기. 자리에 도착하면 true (원본 move 가 maxX 에서 멈춰 준다)
	public boolean walkIn()
	{
		frame++;
		move( SPEED, 0 );
		if ( x >= maxX ) {
			state = State.SEATED;
			return true;
		}
		return false;
	}

	// 나가기. 화면 밖으로 나가면 true
	public boolean walkOut()
	{
		state = State.LEAVING;
		maxX = 1280 + 200;                     // 이동 허용 범위를 화면 밖까지 넓힌다
		frame++;
		move( SPEED + 1, 0 );
		return x > 1280 + 150;
	}

	// 머리 꼭대기 y (말풍선 위치 계산용)
	public int topY()
	{
		return TOP_Y;
	}

	// 원본 paint 를 덮어써서(오버라이딩) 걷기/앉기 그림을 그린다
	@Override
	public void paint( Graphics g )
	{
		BufferedImage img;
		double bob = 0;
		if ( state == State.SEATED ) {
			img = UI.image( type.front() );                   // 정면 그림
		} else {
			// 10프레임마다 걷기1/걷기2 그림을 번갈아 -> 뚜벅뚜벅
			img = UI.image( ( frame / 10 ) % 2 == 0 ? type.walk1() : type.walk2() );
			// 위아래로 통통 (사인 곡선의 절댓값)
			bob = -Math.abs( Math.sin( frame * Math.PI / 10 ) ) * 8;
		}
		g.drawImage( img, x - img.getWidth() / 2, (int) ( y + bob ), null );
	}
}
