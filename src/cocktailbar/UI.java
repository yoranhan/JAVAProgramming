package cocktailbar;   // 이 파일이 cocktailbar 패키지에 속한다는 선언

import java.awt.*;   // Color, Font, Graphics2D 같은 AWT 클래스
import java.awt.image.BufferedImage;   // 그림 한 장(BufferedImage)
import java.io.IOException;   // 그림을 못 읽었을 때의 예외
import java.io.InputStream;   // 그림 파일을 읽는 통로
import java.net.URL;   // 클래스패스 안의 파일 위치(URL)
import java.util.HashMap;   // 캐시용 맵(HashMap)
import javax.imageio.ImageIO;   // 그림 파일을 읽는 도구
import java.text.DecimalFormat;   // 숫자에 쉼표를 넣는 도구
import java.util.ArrayList;   // 목록(ArrayList)

// ===================================================================
//  그리기 도우미 모음 (글씨, 버튼, 상자, 돈 표시)
// ===================================================================
//  화면마다 똑같이 쓰는 그리기 코드를 한곳에 모았다.
//  모든 좌표는 1280 x 720 가상 화면 기준이다.
public class UI   // 그리기 도우미 클래스 (static 메소드만 있어서 UI.text(...) 처럼 바로 씀)
{
	// 자주 쓰는 색
	public static final Color CREAM  = new Color( 255, 240, 214 );   // 크림색 (기본 글씨)
	public static final Color GOLD   = new Color( 255, 210, 100 );   // 금색 (제목, 돈)
	public static final Color ORANGE = new Color( 242, 150, 50 );   // 주황색
	public static final Color DARK   = new Color( 22, 18, 22, 225 );   // 반투명 어두운색
	public static final Color GREEN  = new Color( 46, 160, 90 );   // 초록색
	public static final Color PINK   = new Color( 255, 150, 175 );   // 분홍색 (설명 글)
	public static final Color RED    = new Color( 230, 80, 70 );   // 빨간색 (경고)

	// ---------- 글꼴 : 한글이 나오는 글꼴을 골라서 쓴다 ----------
	private static String family;   // 고른 한글 글꼴 이름 (처음 한 번만 정함)

	private static final HashMap<Integer, Font> fonts = new HashMap<>();   // [최적화] 크기별 글꼴을 한 번만 만든다

	public static Font font( int size )   // 크기에 맞는 글꼴을 돌려주는 메소드
	{
		Font cached = fonts.get( size );   // 이미 만든 크기면
		if ( cached != null ) return cached;   // 그대로 돌려줌
		if ( family == null ) {   // 글꼴을 아직 안 골랐으면
			family = Font.DIALOG;   // 일단 기본 글꼴
			// 찾아볼 한글 글꼴 순서
			String[] wanted = { "맑은 고딕", "Malgun Gothic", "Noto Sans CJK KR", "NanumGothic", "Apple SD Gothic Neo" };
			// 이 컴퓨터에 있는 글꼴 이름들
			String[] have = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
			search:   // 아래 이중 for 문을 한 번에 빠져나갈 때 쓰는 이름표(라벨)
			for ( String w : wanted )   // 원하는 글꼴을 순서대로
				for ( String h : have )   // 컴퓨터 글꼴과 하나씩 비교해서
					if ( h.equals( w ) ) { family = w; break search; }   // 같으면 그 글꼴로 정하고 두 for 문을 모두 빠져나감
		}
		Font f = new Font( family, Font.BOLD, size );   // 굵은 글꼴을 만듦
		fonts.put( size, f );   // 캐시에 저장
		return f;   // 글꼴을 돌려줌
	}

	// ---------- 글씨 ----------
	public static void text( Graphics2D g, String s, int x, int y, int size, Color c )   // 글씨 한 줄 그리기 (가장 기본)
	{
		g.setFont( font( size ) );   // 글꼴
		g.setColor( c );   // 색
		g.drawString( s, x, y );   // 그리기
	}

	// 그림자 있는 글씨 (배경 위에서 잘 보이게)
	public static void shadow( Graphics2D g, String s, int x, int y, int size, Color c )   // 그림자 있는 글씨
	{
		g.setFont( font( size ) );   // 글꼴
		g.setColor( new Color( 0, 0, 0, 170 ) );   // 반투명 검정
		g.drawString( s, x + 2, y + 2 );   // 2픽셀 어긋나게 그림자
		g.setColor( c );   // 본래 색
		g.drawString( s, x, y );   // 그 위에 글씨
	}

	// 가운데 정렬 글씨 (cx = 가운데 x)
	public static void center( Graphics2D g, String s, int cx, int y, int size, Color c )   // 가운데 정렬 글씨
	{
		g.setFont( font( size ) );   // 글꼴
		int w = g.getFontMetrics().stringWidth( s );   // 글씨 폭
		shadow( g, s, cx - w / 2, y, size, c );   // 폭의 절반만큼 왼쪽으로 옮겨서 그림자 글씨로 그림
	}

	// 긴 글을 폭에 맞게 여러 줄로 자르기 (한글은 글자 단위로 자른다)
	// [최적화] 같은 글을 같은 폭으로 자른 결과는 기억해 두고 다시 쓴다 (매 프레임 다시 계산하지 않게)
	private static final HashMap<String, ArrayList<String>> wrapCache = new HashMap<>();

	// 긴 글을 폭에 맞게 여러 줄로 자르는 메소드
	public static ArrayList<String> wrap( Graphics2D g, String s, int size, int width )
	{
		String key = size + "|" + width + "|" + s;   // 크기|폭|글 을 캐시 키로 사용
		ArrayList<String> cached = wrapCache.get( key );   // 저장된 결과가 있는지
		if ( cached != null ) return cached;   // 있으면 그대로 돌려줌
		if ( wrapCache.size() > 300 ) wrapCache.clear();   // 300개가 넘으면 캐시를 비움 (메모리 보호)
		g.setFont( font( size ) );   // 글꼴
		FontMetrics fm = g.getFontMetrics();   // 글자 폭을 재는 도구
		ArrayList<String> lines = new ArrayList<>();   // 결과 줄 목록
		for ( String para : s.split( "\n" ) ) {   // 엔터(\n)로 나뉜 문단을 하나씩
			StringBuilder line = new StringBuilder();   // 지금 만드는 줄
			for ( char ch : para.toCharArray() ) {   // 한 글자씩
				if ( fm.stringWidth( line.toString() + ch ) > width ) {   // 이 글자를 붙이면 폭을 넘을 때
					lines.add( line.toString() );   // 지금 줄을 결과에 넣고
					line.setLength( 0 );   // 새 줄 시작
				}
				line.append( ch );   // 글자 붙이기
			}
			lines.add( line.toString() );   // 문단의 마지막 줄 넣기
		}
		wrapCache.put( key, lines );   // 결과를 캐시에 저장
		return lines;   // 줄 목록을 돌려줌
	}

	// 여러 줄 글씨
	// 여러 줄 글씨 그리기
	public static void paragraph( Graphics2D g, String s, int x, int y, int size, int width, int lineGap, Color c )
	{
		for ( String line : wrap( g, s, size, width ) ) {   // 잘린 줄을 하나씩
			text( g, line, x, y, size, c );   // 그리고
			y += lineGap;   // 줄 간격만큼 아래로
		}
	}

	// ---------- 상자 / 버튼 ----------
	// 어두운 반투명 상자 (도트 느낌 테두리)
	public static void box( Graphics2D g, Rectangle r )   // 어두운 상자 그리기
	{
		g.setColor( new Color( 10, 8, 10, 230 ) );   // 가장 바깥 검은 테두리 색
		g.fillRect( r.x - 4, r.y - 4, r.width + 8, r.height + 8 );   // 4픽셀 바깥 칠하기
		g.setColor( new Color( 120, 110, 118 ) );   // 회색 테두리 색
		g.fillRect( r.x - 2, r.y - 2, r.width + 4, r.height + 4 );   // 2픽셀 바깥 칠하기
		// 위아래 그라데이션
		g.setPaint( new GradientPaint( 0, r.y, new Color( 58, 52, 60 ), 0, r.y + r.height, new Color( 36, 32, 38 ) ) );
		g.fillRect( r.x, r.y, r.width, r.height );   // 상자 안 칠하기
	}

	// 버튼. 마우스가 위에 있으면 밝아지고, enabled=false 면 회색
	public static void button( Graphics2D g, Rectangle r, String label, Point mouse, boolean enabled )   // 버튼 그리기
	{
		boolean hover = enabled && r.contains( mouse );   // 켜져 있고 마우스가 위에 있으면 hover
		g.setColor( new Color( 10, 8, 10 ) );   // 검은 테두리 색
		g.fillRect( r.x - 3, r.y - 3, r.width + 6, r.height + 6 );   // 테두리 칠하기
		// 위쪽 색 : 꺼짐이면 회색, hover 면 밝은 초록, 아니면 초록
		Color top = !enabled ? new Color( 80, 76, 80 ) : hover ? new Color( 70, 200, 120 ) : new Color( 46, 150, 86 );
		// 아래쪽 색 : 위와 같은 규칙
		Color bottom = !enabled ? new Color( 60, 56, 60 ) : hover ? new Color( 40, 150, 80 ) : new Color( 30, 110, 60 );
		g.setPaint( new GradientPaint( 0, r.y, top, 0, r.y + r.height, bottom ) );   // 위아래 그라데이션
		g.fillRect( r.x, r.y, r.width, r.height );   // 버튼 칠하기
		g.setColor( new Color( 255, 255, 255, enabled ? 90 : 30 ) );   // 반투명 흰색
		g.fillRect( r.x, r.y, r.width, 3 );   // 윗부분 3픽셀 하이라이트
		// 글자가 버튼보다 길면 글자 크기를 줄여서 맞춘다
		int size = Math.min( 24, r.height - 18 );   // 글자 크기 (최대 24, 버튼 높이에 맞춤)
		g.setFont( font( size ) );   // 글꼴
		while ( size > 10 && g.getFontMetrics().stringWidth( label ) > r.width - 12 ) {   // 글자가 버튼보다 길면
			size--;   // 한 칸 줄이고
			g.setFont( font( size ) );   // 다시 글꼴
		}
		int w = g.getFontMetrics().stringWidth( label );   // 글자 폭
		shadow( g, label, r.x + ( r.width - w ) / 2, r.y + r.height / 2 + size / 2 - 3, size,   // 버튼 가운데에 그림자 글씨
		        enabled ? Color.WHITE : new Color( 170, 170, 170 ) );   // 꺼져 있으면 회색 글자
	}

	// 간판에 가게 이름 달기 (금색 글씨 + 그림자)
	//  - 아래/오른쪽으로 1칸 밝은 색(파인 홈의 밝은 면) + 그 위에 어두운 갈색 글씨
	//  - 간판 크기에 맞게 글자 크기를 자동으로 줄인다
	private static final HashMap<String, Integer> engraveSize = new HashMap<>();   // [최적화] 맞춘 글자 크기 기억

	public static void engrave( Graphics2D g, String text, Rectangle board )   // 간판에 가게 이름을 새기는 메소드
	{
		String key = text + "|" + board.width + "|" + board.height;   // 이름|간판폭|간판높이 를 캐시 키로
		Integer known = engraveSize.get( key );   // 전에 맞춘 크기가 있는지
		int size = known != null ? known : 40;   // 있으면 그 크기, 없으면 40 부터
		g.setFont( font( size ) );   // 글꼴
		// 글자가 간판 폭이나 높이를 넘는 동안 (처음 한 번만 계산)
		while ( known == null && size > 12 && ( g.getFontMetrics().stringWidth( text ) > board.width - 28
		                       || g.getFontMetrics().getAscent() > board.height - 22 ) ) {
			size--;   // 한 칸 줄이고
			g.setFont( font( size ) );   // 다시 글꼴
		}
		engraveSize.put( key, size );   // 맞춘 크기를 기억
		FontMetrics fm = g.getFontMetrics();   // 글자 크기를 재는 도구
		int x = board.x + ( board.width - fm.stringWidth( text ) ) / 2;   // 간판 가로 가운데
		int y = board.y + ( board.height + fm.getAscent() ) / 2 - 4;   // 간판 세로 가운데
		g.setColor( new Color( 20, 10, 6 ) );        // 그림자
		g.drawString( text, x + 2, y + 2 );   // 그림자 그리기
		g.setColor( new Color( 240, 200, 120 ) );    // 금색 글씨 (어두운 간판 위에 잘 보이게)
		g.drawString( text, x, y );   // 금색 글씨 그리기
	}

	// 가로 막대 게이지 (0.0 ~ 1.0)
	// 가로 막대 게이지 (인내심, 호감도, 흔들기 진행)
	public static void gauge( Graphics2D g, Rectangle r, double ratio, Color c )
	{
		ratio = Math.max( 0, Math.min( 1, ratio ) );   // 비율을 0 ~ 1 사이로 고정
		g.setColor( new Color( 10, 8, 10 ) );   // 검은 테두리 색
		g.fillRect( r.x - 2, r.y - 2, r.width + 4, r.height + 4 );   // 테두리
		g.setColor( new Color( 60, 56, 62 ) );   // 빈 부분 색
		g.fillRect( r.x, r.y, r.width, r.height );   // 막대 전체 칠하기
		g.setColor( c );   // 채울 색
		g.fillRect( r.x, r.y, (int) ( r.width * ratio ), r.height );   // 비율만큼 채움
		g.setColor( new Color( 255, 255, 255, 70 ) );   // 반투명 흰색
		g.fillRect( r.x, r.y, (int) ( r.width * ratio ), r.height / 3 );   // 채운 부분 위 1/3 에 광택
	}

	// ---------- 숫자 표시 ----------
	private static final DecimalFormat COMMA = new DecimalFormat( "#,###" );   // 세 자리마다 쉼표를 넣는 형식

	// 15000 -> "15,000원" , -3200 -> "-3,200원"
	public static String won( long money )   // 돈 표시 글을 만드는 메소드
	{
		// 음수면 "-" + 쉼표 넣은 절댓값 + "원"
		return ( money < 0 ? "-" : "" ) + ( money == 0 ? "0" : COMMA.format( Math.abs( money ) ) ) + "원";
	}

	// 예전엔 "1억 2천만원" 처럼 줄였지만, 모든 금액을 15,000원 처럼 쉼표로 통일했다
	public static String shortWon( long money )   // 짧은 돈 표시 (지금은 won 과 같음)
	{
		return won( money );   // won 을 그대로 부름
	}

	// 평판 별 (★★★★☆)
	public static String stars( double rep )   // 평판을 별 5개 글로 바꾸는 메소드
	{
		int full = (int) Math.round( rep );   // 반올림한 꽉 찬 별 개수
		StringBuilder sb = new StringBuilder();   // 별을 이어 붙일 곳
		for ( int i = 0; i < 5; i++ )   // 5칸을
			sb.append( i < full ? '★' : '☆' );   // 개수만큼은 ★, 나머지는 ☆
		return sb.toString();   // 완성된 별 글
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
	private static final HashMap<String, BufferedImage> cache = new HashMap<>();   // 읽은 그림 캐시 (경로 -> 그림)

	// 그림 가져오기 (없으면 분홍색 "?" 그림을 대신 돌려준다 -> 게임이 멈추지 않게)
	public static BufferedImage image( String path )   // 그림을 가져오는 메소드 (모든 화면이 씀)
	{
		BufferedImage image = cache.get( path );   // 캐시에서 찾아봄
		if ( image != null )   // 있으면
			return image;   // 바로 돌려줌 (파일을 다시 읽지 않음)

		URL url = UI.class.getResource( imagePath + path );   // 클래스패스에서 파일 위치를 찾음
		try {   // 예외가 날 수 있는 부분
			if ( url == null )   // 파일이 없으면
				throw new IOException( "파일이 없음" );   // 직접 예외를 던짐
			try ( InputStream in = url.openStream() ) {   // try-with-resources : 다 쓰면 자동으로 닫힌다
				image = toCompatible( ImageIO.read( in ) );   // 그림을 읽고 화면 형식으로 바꿈
			}
		} catch ( IOException e ) {   // 파일이 없거나 못 읽었으면
			// 16장 예외 처리 : 그림이 없어도 게임은 계속 돌아가게 한다
			System.out.println( "[이미지 없음] " + imagePath + path + "  (" + e.getMessage() + ")" );   // 콘솔에 경고 출력
			image = missingImage();   // 분홍 "?" 그림으로 대신함
		}
		cache.put( path, image );   // 캐시에 저장
		return image;   // 그림을 돌려줌
	}

	// 모자이크 처리한 그림 (알 수 없는 술에 사용)
	//  원래 그림을 block 칸씩 묶어서, 칸 가운데 색으로 칠한다 -> 뭉개진 모자이크
	public static BufferedImage mosaic( String path, int block )   // 모자이크 그림을 만드는 메소드 (알 수 없는 술)
	{
		String key = path + "#mosaic" + block;   // 경로#mosaic크기 를 캐시 키로
		BufferedImage cached = cache.get( key );   // 캐시에서 찾아봄
		if ( cached != null ) return cached;   // 있으면 바로 돌려줌

		BufferedImage src = image( path );   // 원래 그림
		int w = src.getWidth(), h = src.getHeight();   // 원래 그림 크기
		BufferedImage out = new BufferedImage( w, h, BufferedImage.TYPE_INT_ARGB );   // 같은 크기의 빈 그림
		for ( int by = 0; by < h; by += block )   // 세로로 block 칸씩
			for ( int bx = 0; bx < w; bx += block ) {   // 가로로 block 칸씩
				// 칸 가운데 픽셀의 색
				int argb = src.getRGB( Math.min( w - 1, bx + block / 2 ), Math.min( h - 1, by + block / 2 ) );
				for ( int y = by; y < Math.min( h, by + block ); y++ )   // 칸 안의 세로 픽셀을
					for ( int x = bx; x < Math.min( w, bx + block ); x++ )   // 칸 안의 가로 픽셀을
						out.setRGB( x, y, argb );   // 모두 그 색으로 칠함
			}
		cache.put( key, out );   // 캐시에 저장
		return out;   // 모자이크 그림을 돌려줌
	}

	// 그림 파일이 있는지 확인만 하기
	public static boolean exists( String path )   // 그림 파일이 있는지만 확인하는 메소드
	{
		return UI.class.getResource( imagePath + path ) != null;   // 파일 위치가 null 이 아니면 있음
	}

	// 그림을 못 찾았을 때 대신 보여 줄 분홍색 네모
	private static BufferedImage missingImage()   // 그림이 없을 때 대신 보여 줄 그림을 만드는 메소드
	{
		BufferedImage img = new BufferedImage( 64, 64, BufferedImage.TYPE_INT_ARGB );   // 64x64 빈 그림
		Graphics2D g = img.createGraphics();   // 그림에 그릴 붓
		g.setColor( new Color( 255, 0, 200 ) );   // 분홍색
		g.fillRect( 0, 0, 64, 64 );   // 전부 칠하기
		g.setColor( Color.WHITE );   // 흰색
		g.setFont( new Font( Font.DIALOG, Font.BOLD, 40 ) );   // 큰 글꼴
		g.drawString( "?", 20, 46 );   // 가운데에 "?"
		g.dispose();   // 붓 정리
		return img;   // 완성된 그림을 돌려줌
	}

	// [최적화] 읽은 그림을 "화면과 같은 형식"으로 바꿔 둔다.
	//  PNG 를 그대로 쓰면 그릴 때마다 색 형식을 바꾸느라 느려지는 컴퓨터가 있다. (그림 모양은 똑같다)
	static BufferedImage toCompatible( BufferedImage src )   // 그림을 화면과 같은 색 형식으로 바꾸는 메소드
	{
		if ( GraphicsEnvironment.isHeadless() ) return src;   // 화면이 없는 환경이면 그대로 돌려줌
		GraphicsConfiguration gc = GraphicsEnvironment.getLocalGraphicsEnvironment()   // 지금 모니터의 그림 설정을 가져옴
		                           .getDefaultScreenDevice().getDefaultConfiguration();
		// 모니터와 같은 형식의 투명한 빈 그림
		BufferedImage dst = gc.createCompatibleImage( src.getWidth(), src.getHeight(), Transparency.TRANSLUCENT );
		Graphics2D g = dst.createGraphics();   // 그 그림에 그릴 붓
		g.drawImage( src, 0, 0, null );   // 원래 그림을 그대로 옮겨 그림
		g.dispose();   // 붓 정리
		return dst;   // 변환된 그림을 돌려줌
	}
}
