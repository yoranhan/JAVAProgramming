package cocktailbar;   // 이 파일이 cocktailbar 패키지에 속한다는 선언

import java.awt.Graphics;   // 그리기 붓(Graphics)
import java.awt.image.BufferedImage;   // 그림 한 장(BufferedImage)
import java.util.Random;   // 무작위 수(Random)

// ===================================================================
//  손님 한 명  (수업 원본 ObjectByKey 를 상속)
// ===================================================================
//  ObjectByKey 에서 물려받은 것 : x, y 위치 / minX~maxX 이동 허용 범위 / move( 가로, 세로 )
//   -> maxX 를 "앉을 자리(640)"로 정해 두고 move( 6, 0 ) 을 반복하면,
//      원본 move 가 x 를 maxX 에서 더 못 가게 막아 주므로 자리에 도착하면 저절로 멈춘다.
//   -> 나갈 때는 maxX 를 화면 밖으로 넓혀서 오른쪽으로 걸어 나간다.
//  이 클래스에서 새로 만든 것 : 손님 종류(Type), 주문, 남은 시간, 걷기 그림/통통 튀는 연출(paint)
public class Customer extends ObjectByKey   // 손님 클래스. ObjectByKey 를 상속해서 x, y, move() 를 그대로 물려받음
{
	// 손님 종류 (18장 열거형). 손님 한 명당 그림 3장 : 걷기1, 걷기2 (번갈아 보여서 뚜벅뚜벅), 정면(앉았을 때)
	//  [이미지] texture/customer/<종류>_walk1.png / _walk2.png / _front.png  <- 손님 사진 필요 (현재 임시)
	//  [이미지] texture/heroine/heroine_front.png (사용자가 준 그림), heroine_walk1/2.png <- 여주인공 걷는 사진 필요
	public enum Type   // 손님 종류 열거형 (클래스 안의 열거형)
	{
		OFFICE  ( "직장인", "customer/office_" ),   // 직장인 : 화면 이름, 그림 경로 앞부분
		STUDENT ( "대학생", "customer/student_" ),   // 대학생
		OLDMAN  ( "노신사", "customer/oldman_" ),   // 노신사
		TRAVELER( "여행객", "customer/traveler_" ),   // 여행객
		MYSTERY ( "수상한 손님", "customer/mystery_" ),   // 변칙 손님 : 기분 주문 + 10~30초 + 보너스
		HEROINE ( "서하",   "heroine/heroine_" );        // 여주인공

		public final String name;   // 손님 종류 이름
		private final String prefix;   // 그림 경로 앞부분 ("customer/office_" 등)

		Type( String name, String prefix ) { this.name = name; this.prefix = prefix; }   // 생성자 : 이름과 경로 앞부분 저장

		public String walk1() { return prefix + "walk1.png"; }   // 걷기 그림 1 경로
		public String walk2() { return prefix + "walk2.png"; }   // 걷기 그림 2 경로
		public String front() { return prefix + "front.png"; }   // 정면(앉은) 그림 경로

		// 일반 손님 중 하나를 무작위로 (수상한 손님, 여주인공은 제외)
		public static Type random( Random rand )   // 보통 손님 4종 중 하나를 무작위로 고름
		{
			Type[] normal = { OFFICE, STUDENT, OLDMAN, TRAVELER };   // 보통 손님 4종 배열
			return normal[ rand.nextInt( normal.length ) ];   // 그중 하나를 무작위로 돌려줌
		}
	}

	public enum State { WALK_IN, SEATED, LEAVING }   // 손님 상태 : 걸어 들어옴 / 앉음 / 나감

	public static final int SEAT_X = 640;      // 앉는 자리 (화면 가운데) = 원본의 이동 허용 범위 maxX
	public static final int TOP_Y = 230;       // 그림의 머리 꼭대기 y (카운터 높이 547 아래 하반신은 가려진다)
	private static final int SPEED = 6;        // 걷는 속도 (프레임당 픽셀)

	public final Type type;   // 이 손님의 종류
	public State state = State.WALK_IN;   // 지금 상태 (처음엔 걸어 들어오는 중)
	public Order order;   // 이 손님의 주문
	public double timeLeft;                    // 남은 시간(초)
	private int frame;                         // 걸음 애니메이션용 프레임 수

	public Customer( Type type )   // 생성자
	{
		// ObjectByKey( 그림, 시작 x, 시작 y, minX, minY, maxX, maxY )
		// 부모 생성자 : 그림, 시작 x(-120, 화면 왼쪽 밖), y, 이동 범위(최대 x = 자리)
		super( type.front(), -120, TOP_Y, -200, TOP_Y, SEAT_X, TOP_Y );
		this.type = type;   // 종류 저장
	}

	public boolean isHeroine() { return type == Type.HEROINE; }   // 서하인지 확인

	// 걷기. 자리에 도착하면 true (원본 move 가 maxX 에서 멈춰 준다)
	public boolean walkIn()   // 자리까지 걸어오기. 자리에 도착하면 true
	{
		frame++;   // 걸음 프레임 증가
		move( SPEED, 0 );   // 오른쪽으로 SPEED 만큼 이동 (부모의 move, maxX 에서 멈춤)
		if ( x >= maxX ) {   // 자리(maxX)에 도착했으면
			state = State.SEATED;   // 앉은 상태로
			return true;   // 도착했다고 알림
		}
		return false;   // 아직 걷는 중
	}

	// 나가기. 화면 밖으로 나가면 true
	public boolean walkOut()   // 오른쪽 밖으로 걸어 나가기. 다 나가면 true
	{
		state = State.LEAVING;   // 나가는 상태로
		maxX = 1280 + 200;                     // 이동 허용 범위를 화면 밖까지 넓힌다
		frame++;   // 걸음 프레임 증가
		move( SPEED + 1, 0 );   // 들어올 때보다 조금 빠르게 이동
		return x > 1280 + 150;   // 화면 밖으로 완전히 나갔는지
	}

	// 머리 꼭대기 y (말풍선 위치 계산용)
	public int topY()   // 그림 머리 꼭대기 y 돌려주기 (말풍선 위치용)
	{
		return TOP_Y;   // 고정 값 TOP_Y
	}

	// 원본 paint 를 덮어써서(오버라이딩) 걷기/앉기 그림을 그린다
	@Override   // 부모의 paint 를 손님용으로 다시 정의 (오버라이딩)
	public void paint( Graphics g )   // 손님 그리기
	{
		BufferedImage img;   // 그릴 그림
		double bob = 0;   // 위아래 흔들림 정도
		if ( state == State.SEATED ) {   // 앉아 있으면
			img = UI.image( type.front() );                   // 정면 그림
		} else {   // 걷는 중이면
			// 10프레임마다 걷기1/걷기2 그림을 번갈아 -> 뚜벅뚜벅
			// 10프레임마다 걷기 그림 1, 2 를 번갈아 사용
			img = UI.image( ( frame / 10 ) % 2 == 0 ? type.walk1() : type.walk2() );
			// 위아래로 통통 (사인 곡선의 절댓값)
			bob = -Math.abs( Math.sin( frame * Math.PI / 10 ) ) * 8;   // 걸을 때 위아래로 통통 튀는 높이 (최대 8픽셀)
		}
		g.drawImage( img, x - img.getWidth() / 2, (int) ( y + bob ), null );   // 그림 가운데가 x 에 오도록 그림
	}
}
