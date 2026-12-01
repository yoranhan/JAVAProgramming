package cocktailbar;

import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import javax.swing.BorderFactory;
import javax.swing.JTextField;

// ===================================================================
//  이름 입력 화면 (프롤로그가 끝난 뒤)
// ===================================================================
//  - 주인공 이름 : 대화창 이름표에 쓰인다 (최대 8자)
//  - 가게 이름   : 바 화면 위쪽 나무 간판에 새겨진다 (최대 10자)
//  한글 입력이 되도록 진짜 글자 입력칸(JTextField)을 화면 위에 올려 둔다.
//  (그림은 1280x720 기준이므로, 입력칸 위치도 화면 크기에 맞춰 doLayout 에서 다시 계산한다)
public class NamePanel extends ViewPanel
{
	public static final int HERO_MAX = 8, SHOP_MAX = 10;

	private final Rectangle heroRect = new Rectangle( 440, 250, 400, 56 );
	private final Rectangle shopRect = new Rectangle( 440, 370, 400, 56 );
	private final Rectangle signRect = new Rectangle( 487, 455, 306, 60 );    // 간판 미리보기
	private final Rectangle okBtn    = new Rectangle( 520, 565, 240, 64 );

	private final JTextField heroField = new JTextField();
	private final JTextField shopField = new JTextField();
	private String warn = "";
	private int warnFrames;

	public NamePanel( Game game )
	{
		super( game );
		setLayout( null );                       // 입력칸을 우리가 직접 배치
		for ( JTextField f : new JTextField[] { heroField, shopField } ) {
			f.setBackground( new Color( 250, 244, 230 ) );
			f.setForeground( new Color( 50, 30, 20 ) );
			f.setCaretColor( new Color( 50, 30, 20 ) );
			f.setBorder( BorderFactory.createLineBorder( new Color( 120, 80, 50 ), 3 ) );
			f.setHorizontalAlignment( JTextField.CENTER );
			add( f );
		}
		// 엔터 : 주인공 이름 칸 -> 가게 이름 칸 -> 확인
		heroField.addActionListener( e -> shopField.requestFocusInWindow() );
		shopField.addActionListener( e -> confirm() );
	}

	@Override
	public void onShow()
	{
		heroField.setText( "" );
		shopField.setText( "" );
		warnFrames = 0;
		revalidate();
		heroField.requestFocusInWindow();
	}

	// 화면 크기가 바뀔 때마다 입력칸 위치/글자 크기 다시 맞추기
	@Override
	public void doLayout()
	{
		heroField.setBounds( toReal( heroRect ) );
		shopField.setBounds( toReal( shopRect ) );
		Font f = UI.font( (int) Math.max( 12, 28 * screenScale() ) );
		heroField.setFont( f );
		shopField.setFont( f );
	}

	@Override
	public void update()
	{
		if ( warnFrames > 0 ) warnFrames--;
	}

	@Override
	public void onClick( Point p )
	{
		if ( okBtn.contains( p ) ) confirm();
	}

	@Override
	public void onKey( KeyEvent e ) {}       // 글자 입력은 입력칸이 알아서 처리

	private void confirm()
	{
		String hero = heroField.getText().trim(), shop = shopField.getText().trim();
		if ( hero.isEmpty() || shop.isEmpty() ) { showWarn( "두 칸 모두 적어 주세요!" ); return; }
		if ( hero.length() > HERO_MAX ) { showWarn( "주인공 이름 최대 : " + HERO_MAX + "자" ); return; }
		if ( shop.length() > SHOP_MAX ) { showWarn( "가게 이름 최대 : " + SHOP_MAX + "자" ); return; }
		game.finishNames( hero, shop );
	}

	private void showWarn( String s )
	{
		warn = s;
		warnFrames = 120;
	}

	@Override
	protected void draw( Graphics2D g )
	{
		// [이미지] texture/background/name.png  (사용자가 준 바 그림)
		g.drawImage( UI.image( "background/name.png" ), 0, 0, W, H, null );
		g.setColor( new Color( 0, 0, 0, 150 ) );
		g.fillRect( 0, 0, W, H );

		UI.center( g, "가게를 열기 전에…", W / 2, 140, 44, UI.GOLD );
		UI.center( g, "주인공 이름  (최대 " + HERO_MAX + "자)", W / 2, 236, 22, UI.CREAM );
		UI.center( g, "가게 이름  (최대 " + SHOP_MAX + "자)", W / 2, 356, 22, UI.CREAM );

		// 간판 미리보기 : 바 배경의 나무 간판 부분을 잘라 와서 그 위에 가게 이름을 새긴다
		BufferedImage bar = UI.image( "background/bar.png" );
		g.drawImage( bar.getSubimage( BarPanel.SIGN.x, BarPanel.SIGN.y, BarPanel.SIGN.width, BarPanel.SIGN.height ),
		             signRect.x, signRect.y, null );
		String shop = shopField.getText().trim();
		UI.engrave( g, shop.isEmpty() ? "가게 이름" : shop, signRect );

		UI.button( g, okBtn, "영업 시작!", mouse, true );
		if ( warnFrames > 0 )
			UI.center( g, warn, W / 2, 670, 24, UI.RED );
	}
}
