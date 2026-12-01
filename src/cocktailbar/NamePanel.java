package cocktailbar;   // 이 파일이 cocktailbar 패키지에 속한다는 선언

import java.awt.*;   // Rectangle, Color, Font 같은 AWT 클래스
import java.awt.event.KeyEvent;   // 키 이벤트
import java.awt.image.BufferedImage;   // 그림 한 장
import javax.swing.BorderFactory;   // 입력칸 테두리를 만드는 도구
import javax.swing.JTextField;   // 글자 입력칸(JTextField)

// ===================================================================
//  이름 입력 화면 (프롤로그가 끝난 뒤) 가게이름 정하는게 정말 좋아요
// ===================================================================
//  - 주인공 이름 : 대화창 이름표에 쓰임 (최대 8자)
//  - 가게 이름   : 바 화면 위쪽 나무 간판에 새겨짐 (최대 10자)
//  한글 입력이 되도록 진짜 글자 입력칸(JTextField)을 화면 위에 올려 둠
//  (그림은 1280x720 기준이므로, 입력칸 위치도 화면 크기에 맞춰 doLayout 에서 다시 계산)
public class NamePanel extends ViewPanel   // 이름 입력 화면. ViewPanel 을 상속함
{
	public static final int HERO_MAX = 8, SHOP_MAX = 10;   // 주인공 이름 최대 8자, 가게 이름 최대 10자

	private final Rectangle heroRect = new Rectangle( 440, 250, 400, 56 );   // 주인공 이름 입력칸 위치
	private final Rectangle shopRect = new Rectangle( 440, 370, 400, 56 );   // 가게 이름 입력칸 위치
	private final Rectangle signRect = new Rectangle( 487, 455, 306, 60 );    // 간판 미리보기
	private final Rectangle okBtn    = new Rectangle( 520, 565, 240, 64 );   // 확인 버튼 위치

	private final JTextField heroField = new JTextField();   // 주인공 이름 입력칸
	private final JTextField shopField = new JTextField();   // 가게 이름 입력칸
	private String warn = "";   // 경고 글
	private int warnFrames;   // 경고가 남은 시간

	public NamePanel( Game game )   // 생성자
	{
		super( game );   // 부모(ViewPanel) 생성자
		setLayout( null );                       // 입력칸을 우리가 직접 배치
		for ( JTextField f : new JTextField[] { heroField, shopField } ) {   // 입력칸 두 개를 똑같이 꾸밈
			f.setBackground( new Color( 250, 244, 230 ) );   // 입력칸 배경색 (종이 색)
			f.setForeground( new Color( 50, 30, 20 ) );   // 글자 색
			f.setCaretColor( new Color( 50, 30, 20 ) );   // 커서 색
			f.setBorder( BorderFactory.createLineBorder( new Color( 120, 80, 50 ), 3 ) );   // 갈색 테두리
			f.setHorizontalAlignment( JTextField.CENTER );   // 글자를 가운데 정렬
			add( f );   // 패널에 입력칸 붙이기
		}
		// 엔터 : 주인공 이름 칸 -> 가게 이름 칸 -> 확인
		// 주인공 칸에서 Enter -> 가게 이름 칸으로 이동 (람다식)
		heroField.addActionListener( e -> shopField.requestFocusInWindow() );
		shopField.addActionListener( e -> confirm() );   // 가게 이름 칸에서 Enter -> 확인
	}

	@Override
	public void onShow()   // 이 화면이 보일 때마다
	{
		heroField.setText( "" );   // 주인공 칸 비우기
		shopField.setText( "" );   // 가게 칸 비우기
		warnFrames = 0;   // 경고 숨기기
		revalidate();   // 배치를 다시 하라고 알림 (doLayout 이 불림)
		heroField.requestFocusInWindow();   // 주인공 칸에 커서
	}

	// 화면 크기가 바뀔 때마다 입력칸 위치/글자 크기 다시 맞추기
	@Override
	public void doLayout()   // 입력칸 위치를 정하는 메소드 (창 크기가 바뀔 때마다 불림)
	{
		heroField.setBounds( toReal( heroRect ) );   // 가상 위치를 실제 창 위치로 바꿔 배치
		shopField.setBounds( toReal( shopRect ) );   // 가게 칸도 똑같이
		Font f = UI.font( (int) Math.max( 12, 28 * screenScale() ) );   // 화면 배율에 맞춘 글자 크기 (최소 12)
		heroField.setFont( f );   // 주인공 칸 글꼴
		shopField.setFont( f );   // 가게 칸 글꼴
	}

	@Override
	public void update()   // 매 프레임
	{
		if ( warnFrames > 0 ) warnFrames--;   // 경고 시간 줄이기
	}

	@Override
	public void onClick( Point p )   // 클릭 처리
	{
		if ( okBtn.contains( p ) ) confirm();   // 확인 버튼을 누르면 확인
	}

	@Override
	public void onKey( KeyEvent e ) {}       // 글자 입력은 입력칸이 알아서 처리

	private void confirm()   // 입력 확인
	{
		// 두 칸의 글자를 앞뒤 공백 없이 가져옴
		String hero = heroField.getText().trim(), shop = shopField.getText().trim();
		// 하나라도 비어 있으면 경고
		if ( hero.isEmpty() || shop.isEmpty() ) { showWarn( "두 칸 모두 적어 주세요!" ); return; }
		// 주인공 이름이 너무 길면 경고
		if ( hero.length() > HERO_MAX ) { showWarn( "주인공 이름 최대 : " + HERO_MAX + "자" ); return; }
		// 가게 이름이 너무 길면 경고
		if ( shop.length() > SHOP_MAX ) { showWarn( "가게 이름 최대 : " + SHOP_MAX + "자" ); return; }
		game.finishNames( hero, shop );   // 통과하면 게임에 이름을 넘김 -> 1일차 시작
	}

	private void showWarn( String s )   // 경고 보여 주기
	{
		warn = s;   // 경고 글 저장
		warnFrames = 120;   // 120프레임(2초) 동안 보임
	}

	@Override
	protected void draw( Graphics2D g )   // 화면 그리기
	{
		// [이미지] texture/background/name.png  (사용자가 준 바 그림)
		g.drawImage( UI.image( "background/name.png" ), 0, 0, W, H, null );   // 배경 그림
		g.setColor( new Color( 0, 0, 0, 150 ) );   // 반투명 검정
		g.fillRect( 0, 0, W, H );   // 배경을 어둡게

		UI.center( g, "가게를 열기 전에…", W / 2, 140, 44, UI.GOLD );   // 제목
		UI.center( g, "주인공 이름  (최대 " + HERO_MAX + "자)", W / 2, 236, 22, UI.CREAM );   // 주인공 이름 안내
		UI.center( g, "가게 이름  (최대 " + SHOP_MAX + "자)", W / 2, 356, 22, UI.CREAM );   // 가게 이름 안내

		// 간판 미리보기 : 바 배경의 나무 간판 부분을 잘라 와서 그 위에 가게 이름을 새긴다
		BufferedImage bar = UI.image( "background/bar.png" );   // 바 배경 그림
		// 그중 간판 부분만 잘라서
		g.drawImage( bar.getSubimage( BarPanel.SIGN.x, BarPanel.SIGN.y, BarPanel.SIGN.width, BarPanel.SIGN.height ),
		             signRect.x, signRect.y, null );   // 미리보기 자리에 그림
		String shop = shopField.getText().trim();   // 지금 입력한 가게 이름
		// 비어 있으면 "가게 이름", 아니면 입력한 이름을 간판에 새김
		UI.engrave( g, shop.isEmpty() ? "가게 이름" : shop, signRect );

		UI.button( g, okBtn, "영업 시작!", mouse, true );   // 확인 버튼
		if ( warnFrames > 0 )   // 경고가 남아 있으면
			UI.center( g, warn, W / 2, 670, 24, UI.RED );   // 빨간 경고 글
	}
}
