// JAVA 프로그래밍 - https://codereading101.github.io/JAVA/
// 소스파일 - https://github.com/CodeReading101/JAVA/blob/main/Chapter17/GameRankingFile.java
//
// [수정 내역] 수업 원본 GameRankingFile(순위 파일을 한 줄씩 읽고, 정렬해서 다시 쓰기)을 게임 저장 파일로 고쳐 썼다.
//  - 원본의 "아이디<탭>점수" 한 줄 형식을 그대로 살려 "이름<탭>값" 한 줄씩 저장한다. (예: day	12)
//  - 원본 main 의 앞부분(파일 읽기)은 load(), 뒷부분(정렬 후 파일 쓰기)은 save() 메서드가 되었다.
//  [수정] 키보드 입력(Scanner) 대신 파일 이름과 저장할 내용을 매개변수로 받음 / 점수 정렬 -> 이름 순 정렬
//  [추가] 메서드 이름 줄, return 줄

package cocktailbar;   // 이 파일이 cocktailbar 패키지에 속한다는 선언
import java.io.*;   // 파일 읽기/쓰기 클래스(BufferedReader 등)를 쓰겠다는 선언
import java.util.*;   // ArrayList, Collections, Comparator 를 쓰겠다는 선언

public class SaveFile   // 저장 파일 읽기/쓰기 클래스 (수업 GameRankingFile 을 그대로 사용)
{
	// [추가] 저장 파일 읽기 : 파일의 각 줄을 { 이름, 값 } 배열로 돌려준다
	// 파일을 읽어서 [키, 값] 줄 목록으로 돌려줌 (파일이 없으면 IOException 을 던짐)
	public static ArrayList<String[]> load( String filename ) throws IOException {
		ArrayList<String[]> records = new ArrayList<String[]>();   // 읽은 줄들을 담을 목록
		String[] record = new String[2];   // 한 줄을 나눈 결과를 담을 배열
		// 기존 게임 순위 파일 읽기
		// 파일 열기(읽기 모드)
		// 파일을 한 줄씩 읽는 도구를 염
		BufferedReader inRankingFile = new BufferedReader( new FileReader( new File( filename ) ) );
		// 게임 순위 한 줄씩 읽기
		for( String line; ( line = inRankingFile.readLine() ) != null; ) {   // 파일 끝(null)이 나올 때까지 한 줄씩 읽음
			record = line.split( "\t" );   // 탭(\t)을 기준으로 [키, 값] 으로 나눔
			if ( record.length == 2 )   // 정확히 두 칸으로 나뉘었으면
				records.add( record );   // 목록에 추가함
			else {   // 형식이 맞지 않으면
				System.out.print( "(오류) 게임 순위 내용을 읽어올 수 없습니다." );   // 오류 문구를 출력하고
				break;   // 더 읽지 않고 멈춤
			}
		}
		// 파일 닫기(읽기 모드)
		inRankingFile.close();   // 다 읽었으면 파일을 닫음
		return records;   // 읽은 목록을 돌려줌
	}

	// [추가] 저장 파일 쓰기 : { 이름, 값 } 배열들을 한 줄씩 쓴다
	// [키, 값] 목록을 파일에 저장함
	public static void save( String filename, ArrayList<String[]> records ) throws IOException {
		// 이름을 기준으로 정렬 업데이트
		// 저장하기 전에 키 이름 순으로 정렬함 (익명 클래스 Comparator 사용)
		Collections.sort( records, new Comparator<String[]>() {
			@Override
			public int compare( String[] o1, String[] o2 ) {   // 두 줄을 비교하는 방법
				return o1[0].compareTo( o2[0] );   // 키(0번 칸) 글자 순으로 비교함
			}
		});
		// 새 게임 순위 파일 쓰기
		// 파일 열기(쓰기 모드)
		// 파일에 쓰는 도구를 염 (있던 내용은 지워지고 새로 씀)
		BufferedWriter outRankingFile = new BufferedWriter( new FileWriter( new File( filename ) ) );
		// 게임 순위 한 줄씩 쓰기
		int index=0;   // 줄 번호 (콘솔 출력용)
		for( String[] one : records ) {   // 목록의 줄을 하나씩 꺼내서
			System.out.println( ++index + ") " + one[0] + "\t" + one[1] );   // 콘솔에 확인용으로 출력하고
			outRankingFile.write( one[0] + "\t" + one[1] + "\n" );   // "키<탭>값" 형식으로 파일에 씀
		}
		// 파일 닫기(쓰기 모드)
		outRankingFile.close();   // 다 썼으면 파일을 닫음 (닫아야 실제로 저장됨)
	}
}
