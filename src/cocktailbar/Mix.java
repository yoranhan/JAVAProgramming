package cocktailbar;

import java.awt.Color;
import java.util.EnumMap;
import java.util.Map;

// ===================================================================
//  셰이커 속 내용물
// ===================================================================
//  재료를 클릭할 때마다 add() 로 1개씩 들어간다.
//  EnumMap<재료, 개수> 로 저장한다. (18장 제네릭)
public class Mix
{
	public static final int MAX = 8;   // 셰이커에 넣을 수 있는 최대 개수

	private final EnumMap<Ingredient, Integer> parts = new EnumMap<>( Ingredient.class );

	public void add( Ingredient ing )
	{
		parts.put( ing, count( ing ) + 1 );
	}

	public void clear()                    { parts.clear(); }
	public boolean isEmpty()               { return parts.isEmpty(); }
	public Map<Ingredient, Integer> parts(){ return parts; }

	public int count( Ingredient ing )
	{
		Integer n = parts.get( ing );
		return n == null ? 0 : n;
	}

	public int total()
	{
		int sum = 0;
		for ( int n : parts.values() )
			sum += n;
		return sum;
	}

	// 레시피와 정확히 똑같으면 그 레시피, 아니면 null
	public Recipe findRecipe()
	{
		for ( Recipe r : Recipe.values() )
			if ( r.matches( this ) )
				return r;
		return null;
	}

	// 가장 비슷한 레시피 (그림을 고를 때 사용)
	public Recipe closest()
	{
		Recipe best = Recipe.GIN_ROCK;
		for ( Recipe r : Recipe.values() )
			if ( r.distance( this ) < best.distance( this ) )
				best = r;
		return best;
	}

	// 재료 색을 섞은 액체 색 (개수만큼 가중 평균)
	public Color color()
	{
		int r = 0, g = 0, b = 0, n = 0;
		for ( Map.Entry<Ingredient, Integer> e : parts.entrySet() ) {
			Color c = e.getKey().color;
			r += c.getRed() * e.getValue();
			g += c.getGreen() * e.getValue();
			b += c.getBlue() * e.getValue();
			n += e.getValue();
		}
		if ( n == 0 ) return new Color( 0, 0, 0, 0 );
		return new Color( r / n, g / n, b / n, 220 );
	}
}
