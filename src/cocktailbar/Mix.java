package cocktailbar;   // 이 파일이 cocktailbar 패키지에 속한다는 선언

import java.awt.Color;   // 액체 색을 만들 때 쓰는 Color 클래스
import java.util.EnumMap;   // 열거형을 키로 쓰는 빠른 맵(EnumMap)
import java.util.Map;   // 맵의 공통 타입(Map)

// ===================================================================
//  셰이커 속 내용물
// ===================================================================
//  재료를 클릭할 때마다 add() 로 1개씩 들어간다.
//  EnumMap<재료, 개수> 로 저장한다. (18장 제네릭)
public class Mix   // 셰이커 안에 든 재료를 세는 클래스
{
	public static final int MAX = 8;   // 셰이커에 넣을 수 있는 최대 개수

	// 재료 -> 넣은 개수 를 저장하는 맵 (18장 제네릭)
	private final EnumMap<Ingredient, Integer> parts = new EnumMap<>( Ingredient.class );

	public void add( Ingredient ing )   // 재료 하나를 넣는 메소드
	{
		parts.put( ing, count( ing ) + 1 );   // 지금 개수 + 1 로 바꿔 넣음
	}

	public void clear()                    { parts.clear(); }   // 셰이커 비우기
	public boolean isEmpty()               { return parts.isEmpty(); }   // 비어 있는지 확인
	public Map<Ingredient, Integer> parts(){ return parts; }   // 넣은 재료 맵을 그대로 돌려줌

	public int count( Ingredient ing )   // 특정 재료를 몇 개 넣었는지 돌려줌
	{
		Integer n = parts.get( ing );   // 맵에서 개수를 꺼냄 (없으면 null)
		return n == null ? 0 : n;   // null 이면 0, 아니면 그 개수
	}

	public int total()   // 넣은 재료의 전체 개수
	{
		int sum = 0;   // 합계를 담을 변수
		for ( int n : parts.values() )   // 맵의 개수들을 하나씩 꺼내서
			sum += n;   // 더함
		return sum;   // 합계를 돌려줌
	}

	// 레시피와 정확히 똑같으면 그 레시피, 아니면 null
	public Recipe findRecipe()   // 넣은 재료와 똑같은 레시피를 찾는 메소드
	{
		for ( Recipe r : Recipe.values() )   // 21가지 레시피를 하나씩 보면서
			if ( r.matches( this ) )   // 재료와 개수가 완전히 같으면
				return r;   // 그 레시피를 돌려줌
		return null;   // 맞는 레시피가 없으면 null (알 수 없는 술)
	}

	// 가장 비슷한 레시피 (그림을 고를 때 사용)
	public Recipe closest()   // 가장 비슷한 레시피를 찾는 메소드 (알 수 없는 술 그림에 사용)
	{
		Recipe best = Recipe.GIN_ROCK;   // 일단 첫 번째 레시피를 가장 비슷하다고 놓고
		for ( Recipe r : Recipe.values() )   // 모든 레시피를 보면서
			if ( r.distance( this ) < best.distance( this ) )   // 차이가 더 작은 레시피가 있으면
				best = r;   // 그것으로 바꿈
		return best;   // 가장 비슷한 레시피를 돌려줌
	}

	// 재료 색을 섞은 액체 색 (개수만큼 가중 평균)
	public Color color()   // 셰이커 속 액체 색을 계산하는 메소드
	{
		int r = 0, g = 0, b = 0, n = 0;   // 빨강, 초록, 파랑 합계와 전체 개수
		for ( Map.Entry<Ingredient, Integer> e : parts.entrySet() ) {   // 재료와 개수를 한 쌍씩 꺼내서
			Color c = e.getKey().color;   // 그 재료의 색
			r += c.getRed() * e.getValue();   // 빨강 값 × 개수 를 더함
			g += c.getGreen() * e.getValue();   // 초록 값 × 개수 를 더함
			b += c.getBlue() * e.getValue();   // 파랑 값 × 개수 를 더함
			n += e.getValue();   // 개수를 더함
		}
		if ( n == 0 ) return new Color( 0, 0, 0, 0 );   // 아무것도 없으면 완전히 투명한 색
		return new Color( r / n, g / n, b / n, 220 );   // 개수로 나눈 평균 색을 조금 투명하게(220) 돌려줌
	}
}
