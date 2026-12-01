package cocktailbar;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.HashMap;
import javax.imageio.ImageIO;
import java.text.DecimalFormat;
import java.util.ArrayList;

// ===================================================================
//  그리기 도우미 모음 (글씨, 버튼, 상자, 돈 표시)
// ===================================================================
//  화면마다 똑같이 쓰는 그리기 코드를 한곳에 모았다.
//  모든 좌표는 1280 x 720 가상 화면 기준이다.
public class UI
{
	// 자주 쓰는 색
	public static final Color CREAM  = new Color( 255, 240, 214 );
	public static final Color GOLD   = new Color( 255, 210, 100 );
	public static final Color ORANGE = new Color( 242, 150, 50 );
	public static final Color DARK   = new Color( 22, 18, 22, 225 );
	public static final Color GREEN  = new Color( 46, 160, 90 );
	public static final Color PINK   = new Color( 255, 150, 175 );
	public static final Color RED    = new Color( 230, 80, 70 );

	// ---------- 글꼴 : 한글이 나오는 글꼴을 골라서 쓴다 ----------
	private static String family;

	private static final HashMap<Integer, Font> fonts = new HashMap<>();   // [최적화] 크기별 글꼴을 한 번만 만든다

	public static Font font( int size )
	{
		Font cached = fonts.get( size );
		if ( cached != null ) return cached;
		if ( family == null ) {
			family = Font.DIALOG;
			String[] wanted = { "맑은 고딕", "Malgun Gothic", "Noto Sans CJK KR", "NanumGothic", "Apple SD Gothic Neo" };
			String[] have = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
			search:
			for ( String w : wanted )
				for ( String h : have )
					if ( h.equals( w ) ) { family = w; break search; }
		}
		Font f = new Font( family, Font.BOLD, size );
		fonts.put( size, f );
		return f;
	}

	// ---------- 글씨 ----------
	public static void text( Graphics2D g, String s, int x, int y, int size, Color c )
	{
		g.setFont( font( size ) );
		g.setColor( c );
		g.drawString( s, x, y );
	}

	// 그림자 있는 글씨 (배경 위에서 잘 보이게)
	public static void shadow( Graphics2D g, String s, int x, int y, int size, Color c )
	{
		g.setFont( font( size ) );
		g.setColor( new Color( 0, 0, 0, 170 ) );
		g.drawString( s, x + 2, y + 2 );
		g.setColor( c );
		g.drawString( s, x, y );
	}

	// 가운데 정렬 글씨 (cx = 가운데 x)
	public static void center( Graphics2D g, String s, int cx, int y, int size, Color c )
	{
		g.setFont( font( size ) );
		int w = g.getFontMetrics().stringWidth( s );
		shadow( g, s, cx - w / 2, y, size, c );
	}

	// 긴 글을 폭에 맞게 여러 줄로 자르기 (한글은 글자 단위로 자른다)
	// [최적화] 같은 글을 같은 폭으로 자른 결과는 기억해 두고 다시 쓴다 (매 프레임 다시 계산하지 않게)
	private static final HashMap<String, ArrayList<String>> wrapCache = new HashMap<>();

	public static ArrayList<String> wrap( Graphics2D g, String s, int size, int width )
	{
		String key = size + "|" + width + "|" + s;
		ArrayList<String> cached = wrapCache.get( key );
		if ( cached != null ) return cached;
		if ( wrapCache.size() > 300 ) wrapCache.clear();
		g.setFont( font( size ) );
		FontMetrics fm = g.getFontMetrics();
		ArrayList<String> lines = new ArrayList<>();
		for ( String para : s.split( "\n" ) ) {
			StringBuilder line = new StringBuilder();
			for ( char ch : para.toCharArray() ) {
				if ( fm.stringWidth( line.toString() + ch ) > width ) {
					lines.add( line.toString() );
					line.setLength( 0 );
				}
				line.append( ch );
			}
			lines.add( line.toString() );
		}
		wrapCache.put( key, lines );
		return lines;
	}

	// 여러 줄 글씨
	public static void paragraph( Graphics2D g, String s, int x, int y, int size, int width, int lineGap, Color c )
	{
		for ( String line : wrap( g, s, size, width ) ) {
			text( g, line, x, y, size, c );
			y += lineGap;
		}
	}

	// ---------- 상자 / 버튼 ----------
	// 어두운 반투명 상자 (도트 느낌 테두리)
	public static void box( Graphics2D g, Rectangle r )
	{
		g.setColor( new Color( 10, 8, 10, 230 ) );
		g.fillRect( r.x - 4, r.y - 4, r.width + 8, r.height + 8 );
		g.setColor( new Color( 120, 110, 118 ) );
		g.fillRect( r.x - 2, r.y - 2, r.width + 4, r.height + 4 );
		g.setPaint( new GradientPaint( 0, r.y, new Color( 58, 52, 60 ), 0, r.y + r.height, new Color( 36, 32, 38 ) ) );
		g.fillRect( r.x, r.y, r.width, r.height );
	}

	// 버튼. 마우스가 위에 있으면 밝아지고, enabled=false 면 회색
	public static void button( Graphics2D g, Rectangle r, String label, Point mouse, boolean enabled )
	{
		boolean hover = enabled && r.contains( mouse );
		g.setColor( new Color( 10, 8, 10 ) );
		g.fillRect( r.x - 3, r.y - 3, r.width + 6, r.height + 6 );
		Color top = !enabled ? new Color( 80, 76, 80 ) : hover ? new Color( 70, 200, 120 ) : new Color( 46, 150, 86 );
		Color bottom = !enabled ? new Color( 60, 56, 60 ) : hover ? new Color( 40, 150, 80 ) : new Color( 30, 110, 60 );
		g.setPaint( new GradientPaint( 0, r.y, top, 0, r.y + r.height, bottom ) );
		g.fillRect( r.x, r.y, r.width, r.height );
		g.setColor( new Color( 255, 255, 255, enabled ? 90 : 30 ) );
		g.fillRect( r.x, r.y, r.width, 3 );
		// 글자가 버튼보다 길면 글자 크기를 줄여서 맞춘다
		int size = Math.min( 24, r.height - 18 );
		g.setFont( font( size ) );
		while ( size > 10 && g.getFontMetrics().stringWidth( label ) > r.width - 12 ) {
			size--;
			g.setFont( font( size ) );
		}
		int w = g.getFontMetrics().stringWidth( label );
		shadow( g, label, r.x + ( r.width - w ) / 2, r.y + r.height / 2 + size / 2 - 3, size,
		        enabled ? Color.WHITE : new Color( 170, 170, 170 ) );
	}

	// 간판에 가게 이름 달기 (금색 글씨 + 그림자)
	//  - 아래/오른쪽으로 1칸 밝은 색(파인 홈의 밝은 면) + 그 위에 어두운 갈색 글씨
	//  - 간판 크기에 맞게 글자 크기를 자동으로 줄인다
	private static final HashMap<String, Integer> engraveSize = new HashMap<>();   // [최적화] 맞춘 글자 크기 기억

	public static void engrave( Graphics2D g, String text, Rectangle board )
	{
		String key = text + "|" + board.width + "|" + board.height;
		Integer known = engraveSize.get( key );
		int size = known != null ? known : 40;
		g.setFont( font( size ) );
		while ( known == null && size > 12 && ( g.getFontMetrics().stringWidth( text ) > board.width - 28
		                       || g.getFontMetrics().getAscent() > board.height - 22 ) ) {
			size--;
			g.setFont( font( size ) );
		}
		engraveSize.put( key, size );
		FontMetrics fm = g.getFontMetrics();
		int x = board.x + ( board.width - fm.stringWidth( text ) ) / 2;
		int y = board.y + ( board.height + fm.getAscent() ) / 2 - 4;
		g.setColor( new Color( 20, 10, 6 ) );        // 그림자
		g.drawString( text, x + 2, y + 2 );
		g.setColor( new Color( 240, 200, 120 ) );    // 금색 글씨 (어두운 간판 위에 잘 보이게)
		g.drawString( text, x, y );
	}

	// 가로 막대 게이지 (0.0 ~ 1.0)
	public static void gauge( Graphics2D g, Rectangle r, double ratio, Color c )
	{
		ratio = Math.max( 0, Math.min( 1, ratio ) );
		g.setColor( new Color( 10, 8, 10 ) );
		g.fillRect( r.x - 2, r.y - 2, r.width + 4, r.height + 4 );
		g.setColor( new Color( 60, 56, 62 ) );
		g.fillRect( r.x, r.y, r.width, r.height );
		g.setColor( c );
		g.fillRect( r.x, r.y, (int) ( r.width * ratio ), r.height );
		g.setColor( new Color( 255, 255, 255, 70 ) );
		g.fillRect( r.x, r.y, (int) ( r.width * ratio ), r.height / 3 );
	}

	// ---------- 숫자 표시 ----------
	private static final DecimalFormat COMMA = new DecimalFormat( "#,###" );

	// 15000 -> "15,000원" , -3200 -> "-3,200원"
	public static String won( long money )
	{
		return ( money < 0 ? "-" : "" ) + ( money == 0 ? "0" : COMMA.format( Math.abs( money ) ) ) + "원";
	}

	// 예전엔 "1억 2천만원" 처럼 줄였지만, 모든 금액을 15,000원 처럼 쉼표로 통일했다
	public static String shortWon( long money )
	{
		return won( money );
	}

	// 평판 별 (★★★★☆)
	public static String stars( double rep )
	{
		int full = (int) Math.round( rep );
		StringBuilder sb = new StringBuilder();
		for ( int i = 0; i < 5; i++ )
			sb.append( i < full ? '★' : '☆' );
		return sb.toString();
	}

	// ==================================================================
	//  그림 불러오기
	// ==================================================================
	//  모든 그림은 src/texture/ 폴더 안에 종류별 하위 폴더로 나눠 두었다.
	//     background 배경 / customer 손님 / heroine 여주인공 / hero 주인공 / bottle 기본 술
	//     mixer 부재료 / glass 빈 잔 / drink 완성된 칵테일 / shaker 셰이커 / ui 말풍선·하트 / prologue 만화
	//  UI.image( "background/bar.png" ) 처럼 texture 아래 경로만 적으면 된다.
	//  "클래스패스" 기준으로 찾기 때문에 C: / D: 어디에 설치해도, jar 로 묶어도 동작한다.
	//  한 번 읽은 그림은 HashMap 에 저장해 두고(캐시) 다시 쓰므로 빠르다. (18장 제네릭)
	public static String imagePath = "/texture/";      // 그림 폴더 (메인에서 정해 준다)
	private static final HashMap<String, BufferedImage> cache = new HashMap<>();

	// 그림 가져오기 (없으면 분홍색 "?" 그림을 대신 돌려준다 -> 게임이 멈추지 않게)
	public static BufferedImage image( String path )
	{
		BufferedImage image = cache.get( path );
		if ( image != null )
			return image;

		URL url = UI.class.getResource( imagePath + path );
		try {
			if ( url == null )
				throw new IOException( "파일이 없음" );
			try ( InputStream in = url.openStream() ) {   // try-with-resources : 다 쓰면 자동으로 닫힌다
				image = toCompatible( ImageIO.read( in ) );
			}
		} catch ( IOException e ) {
			// 16장 예외 처리 : 그림이 없어도 게임은 계속 돌아가게 한다
			System.out.println( "[이미지 없음] " + imagePath + path + "  (" + e.getMessage() + ")" );
			image = missingImage();
		}
		cache.put( path, image );
		return image;
	}

	// 모자이크 처리한 그림 (알 수 없는 술에 사용)
	//  원래 그림을 block 칸씩 묶어서, 칸 가운데 색으로 칠한다 -> 뭉개진 모자이크
	public static BufferedImage mosaic( String path, int block )
	{
		String key = path + "#mosaic" + block;
		BufferedImage cached = cache.get( key );
		if ( cached != null ) return cached;

		BufferedImage src = image( path );
		int w = src.getWidth(), h = src.getHeight();
		BufferedImage out = new BufferedImage( w, h, BufferedImage.TYPE_INT_ARGB );
		for ( int by = 0; by < h; by += block )
			for ( int bx = 0; bx < w; bx += block ) {
				int argb = src.getRGB( Math.min( w - 1, bx + block / 2 ), Math.min( h - 1, by + block / 2 ) );
				for ( int y = by; y < Math.min( h, by + block ); y++ )
					for ( int x = bx; x < Math.min( w, bx + block ); x++ )
						out.setRGB( x, y, argb );
			}
		cache.put( key, out );
		return out;
	}

	// 그림 파일이 있는지 확인만 하기
	public static boolean exists( String path )
	{
		return UI.class.getResource( imagePath + path ) != null;
	}

	// 그림을 못 찾았을 때 대신 보여 줄 분홍색 네모
	private static BufferedImage missingImage()
	{
		BufferedImage img = new BufferedImage( 64, 64, BufferedImage.TYPE_INT_ARGB );
		Graphics2D g = img.createGraphics();
		g.setColor( new Color( 255, 0, 200 ) );
		g.fillRect( 0, 0, 64, 64 );
		g.setColor( Color.WHITE );
		g.setFont( new Font( Font.DIALOG, Font.BOLD, 40 ) );
		g.drawString( "?", 20, 46 );
		g.dispose();
		return img;
	}

	// [최적화] 읽은 그림을 "화면과 같은 형식"으로 바꿔 둔다.
	//  PNG 를 그대로 쓰면 그릴 때마다 색 형식을 바꾸느라 느려지는 컴퓨터가 있다. (그림 모양은 똑같다)
	static BufferedImage toCompatible( BufferedImage src )
	{
		if ( GraphicsEnvironment.isHeadless() ) return src;
		GraphicsConfiguration gc = GraphicsEnvironment.getLocalGraphicsEnvironment()
		                           .getDefaultScreenDevice().getDefaultConfiguration();
		BufferedImage dst = gc.createCompatibleImage( src.getWidth(), src.getHeight(), Transparency.TRANSLUCENT );
		Graphics2D g = dst.createGraphics();
		g.drawImage( src, 0, 0, null );
		g.dispose();
		return dst;
	}
}
