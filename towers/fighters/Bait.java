package towers.fighters;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;
import java.awt.geom.PathIterator;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import gameengine.drawing.Color;
import gameengine.elements.Element;
import gameengine.elements.List.Stat;
import gameengine.elements.RectArea;
import gameengine.geometry.pos.Point;
import gameengine.geometry.pos.Position;
import gameengine.shapes.Circle;
import gameengine.shapes.Shape;
import towers.Fighter;
import towers.ServerGame;
import towers.net.elements.ServTower;

public class Bait extends Fighter<Bait.BaitDecl> {
	private static final long serialVersionUID = 5570098603529567852L;
	public static final float
		MANA_PRICE = 80,
		LIFE = 40,
		ENEMY_SEARCH_RADIUS = Fighter.AVERAGE_RADIUS,
		SPEED = Fighter.AVERAGE_SPEED;
	
	
	public static final BaitDecl DECLARATION = new BaitDecl(); 

	public transient float attackCouldown = -1;

	public Bait(ServTower tower, boolean player, BaitDecl declarator, float upgrade) {
		super(tower, player, declarator, upgrade);
	}
	
	@Override
	public Shape[] colorDraw(Color color) {
		return new Shape[] {Circle.newFull(color)};
	}

	@Override
	public Position dim() {
		return new Position(Fighter.LITTLE, Fighter.LITTLE);
	}
	
	

	
	@Override
	public void toTarget(ServerGame game) {
		this.attackCouldown = this.attack(false, this.attackCouldown, this.declarator.speedAttack, game.speed, this.declarator.damages, game);
	}

	@Override
	public void toTower(ServerGame game) {
		this.attackCouldown = this.attack(true, this.attackCouldown, this.declarator.speedAttack, game.speed, this.declarator.damages, game);
	}
	
	public static class BaitDecl extends Fighter.FighterDecl<Bait> {
		private static final long serialVersionUID = -6410868043129515334L;

		@Stat
		public final float damages = 15;
		
		@Stat("speed attack")
		public final float speedAttack = .1f; 
		
		public final float attackDistance = 10f;
		
		
		public BaitDecl() {
			super(LIFE, SPEED, MANA_PRICE, ENEMY_SEARCH_RADIUS);
		}

		@Override
		public Shape drawnShape(Color color) {
			return new Shape(color) {
				private static final long serialVersionUID = 128401754624066865L;

				private static final Position[] POINTS = Fighter.wellPlace(new Position[] {
					// Triangle
					new Position( 6, 2),
					new Position(10, 2),
					new Position( 8, 9),
					
					// Circle
					new Position(7, 10.5f),
					new Position(9, 12.5f),
				});
				
				@Override
				public Position[] drawPoints() {
					return POINTS;
				}
				
				@Override
				public void draw(Point[] points, Graphics2D g) {
					g.setColor(this.color.awt());
					
					// triangle
					{
						int[] x = {points[0].x, points[1].x, points[2].x};
						int[] y = {points[0].y, points[1].y, points[2].y};
						g.fillPolygon(x, y, 3);						
					}
					
					// circle
					final short
						x = points[3].x,
						y = points[3].y,
						sizeX = (short)(points[4].x - x),
						sizeY = (short)(points[4].y - y);

					g.fillOval(x, y, sizeX, sizeY);
					
					
				}
				
				@Override
				public Position[] collPoints() {
					return Circle.POINTS;
				}
			};
		}

		
		
		@Override
		public String name() {
			return Bait.class.getSimpleName();
		}
		
		@Override
		public Bait generate(ServTower tower, float upgrade) throws CloneNotSupportedException {
			return new Bait(tower, tower.player, this, upgrade);
		}

		
	}
}
