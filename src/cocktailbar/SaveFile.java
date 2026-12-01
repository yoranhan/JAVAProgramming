// JAVA 프로그래밍 - https://codereading101.github.io/JAVA/
// 소스파일 - https://github.com/CodeReading101/JAVA/blob/main/Chapter17/GameRankingFile.java
//
// [수정 내역] 수업 원본 GameRankingFile(순위 파일을 한 줄씩 읽고, 정렬해서 다시 쓰기)을 게임 저장 파일로 고쳐 썼다.
//  - 원본의 "아이디<탭>점수" 한 줄 형식을 그대로 살려 "이름<탭>값" 한 줄씩 저장한다. (예: day	12)
//  - 원본 main 의 앞부분(파일 읽기)은 load(), 뒷부분(정렬 후 파일 쓰기)은 save() 메서드가 되었다.
//  [수정] 키보드 입력(Scanner) 대신 파일 이름과 저장할 내용을 매개변수로 받음 / 점수 정렬 -> 이름 순 정렬
//  [추가] 메서드 이름 줄, return 줄

package cocktailbar;
import java.io.*;
import java.util.*;

public class SaveFile
{
	// [추가] 저장 파일 읽기 : 파일의 각 줄을 { 이름, 값 } 배열로 돌려준다
	public static ArrayList<String[]> load( String filename ) throws IOException {
		ArrayList<String[]> records = new ArrayList<String[]>();
		String[] record = new String[2];
		// 기존 게임 순위 파일 읽기
		// 파일 열기(읽기 모드)
		BufferedReader inRankingFile = new BufferedReader( new FileReader( new File( filename ) ) );
		// 게임 순위 한 줄씩 읽기
		for( String line; ( line = inRankingFile.readLine() ) != null; ) {
			record = line.split( "\t" );
			if ( record.length == 2 )
				records.add( record );
			else {
				System.out.print( "(오류) 게임 순위 내용을 읽어올 수 없습니다." );
				break;
			}
		}
		// 파일 닫기(읽기 모드)
		inRankingFile.close();
		return records;
	}

	// [추가] 저장 파일 쓰기 : { 이름, 값 } 배열들을 한 줄씩 쓴다
	public static void save( String filename, ArrayList<String[]> records ) throws IOException {
		// 이름을 기준으로 정렬 업데이트
		Collections.sort( records, new Comparator<String[]>() {
			@Override
			public int compare( String[] o1, String[] o2 ) {
				return o1[0].compareTo( o2[0] );
			}
		});
		// 새 게임 순위 파일 쓰기
		// 파일 열기(쓰기 모드)
		BufferedWriter outRankingFile = new BufferedWriter( new FileWriter( new File( filename ) ) );
		// 게임 순위 한 줄씩 쓰기
		int index=0;
		for( String[] one : records ) {
			System.out.println( ++index + ") " + one[0] + "\t" + one[1] );
			outRankingFile.write( one[0] + "\t" + one[1] + "\n" );
		}
		// 파일 닫기(쓰기 모드)
		outRankingFile.close();
	}
}
