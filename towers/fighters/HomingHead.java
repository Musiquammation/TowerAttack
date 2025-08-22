package towers.fighters;

import java.awt.Graphics2D;
import java.util.ArrayList;

import gameengine.drawing.Color;
import gameengine.elements.Element;
import gameengine.elements.RectArea;
import gameengine.elements.List.Stat;
import gameengine.geometry.pos.Point;
import gameengine.geometry.pos.Position;
import gameengine.shapes.Circle;
import gameengine.shapes.Shape;
import towers.Fighter;
import towers.ServerGame;
import towers.net.elements.ServTower;

public class HomingHead extends Fighter<HomingHead.HomingHeadDecl> {
	private static final long serialVersionUID = -4671791164664297324L;
	
	public static final float
		MANA_PRICE = 200,
		LIFE = 200,
		SPEED = Fighter.GOOD_FAST_SPEED;
	
	public static final HomingHeadDecl DECLARATION = new HomingHeadDecl(); 
	
	public HomingHead(ServTower tower, boolean player, HomingHeadDecl declarator, float upgrade) {
		super(tower, player, declarator, upgrade);
	}

	@Override
	public Shape[] colorDraw(Color color) {
		return new Shape[] {Circle.newFull(color)};
	}

	@Override
	public Position dim() {
		return new Position(Fighter.MEDIUM, Fighter.MEDIUM);
	}

	@Override
	public boolean canBeHit(float damages, Fighter<?> aggressor) {
		if (this.target == null)
			this.target = aggressor;
		
		return true;
	}
	
	
	
	
	@SuppressWarnings("unchecked")
	public void toVoid(ServerGame game) {
		this.towerTarget = (ServTower) game.engine.getNearest(ServTower.class, getCenter(), tower -> ((ServTower)tower).player != this.player, 0, Float.POSITIVE_INFINITY);
	}
	
	
	@SuppressWarnings("unchecked")
	@Override
	public void toTarget(ServerGame game) {
		if (this.target.life <= 0) {
			this.target = null;
			return;
		}
		
		if (this.distance(this.target) < this.declarator.explosionActivationRadius * this.declarator.explosionActivationRadius) {
			// explode
			for (var i : (ArrayList<Fighter<?>>)game.engine.inRange(Fighter.class, getCenter(), this.declarator.explosionRadius))
				if (i.player != this.player)
					i.hitBy(this.declarator.damages, this);
			
			for (var i : (ArrayList<ServTower>)game.engine.inRange(ServTower.class, getCenter(), this.declarator.explosionRadius))
				if (i.player != this.player)
					i.hitBy(this.declarator.damages, game);
			
			this.life = 0;
		
		} else {
			this.pos.add(
				this.getCenter().lock(this.target.getCenter()),
				game.speed * this.declarator.speed
			);		
		}
	}

	@SuppressWarnings("unchecked")
	@Override
	public void toTower(ServerGame game) {
		if (this.distance(this.towerTarget) < this.declarator.explosionActivationRadius * this.declarator.explosionActivationRadius) {
			// explode
			for (var i : (ArrayList<Fighter<?>>)game.engine.inRange(Fighter.class, getCenter(), this.declarator.explosionRadius))
				if (i.player != this.player)
					i.hitBy(this.declarator.damages, this);
			
			for (var i : (ArrayList<ServTower>)game.engine.inRange(ServTower.class, getCenter(), this.declarator.explosionRadius))
				if (i.player != this.player)
					i.hitBy(this.declarator.damages, game);
			
			this.life = 0;
		
		} else {
			this.pos.add(
				this.getCenter().lock(this.towerTarget.getCenter()),
				game.speed * this.declarator.speed
			);		
		}
		
	}
	
	public static class HomingHeadDecl extends Fighter.FighterDecl<HomingHead> {

		private static final long serialVersionUID = 5342128438775622720L;

		@Stat
		public float damages = 150;
		
		@Stat
		public float explosionActivationRadius = 30f;
		
		public float explosionRadius = Fighter.AVERAGE_RADIUS;
		
		public HomingHeadDecl() {
			super(LIFE, SPEED, MANA_PRICE, 0);
		}

		@Override
		public String name() {
			return HomingHead.class.getSimpleName();
		}
		
		@Override
		public HomingHead generate(ServTower tower, float upgrade) throws CloneNotSupportedException {
			return new HomingHead(tower, tower.player, this, upgrade);
		}

		@Override
		public Shape drawnShape(Color color) {
			return new Shape(color) {
				private static final long serialVersionUID = -3938071148782108964L;
				
				private static final Position[] POINTS = Fighter.wellPlace(new Position[] {
					// inclined square
					new Position( 8,  0),
					new Position(16,  8),
					new Position( 8, 16),
					new Position( 0,  8),
					
					// normal square
					new Position( 2,  2),
					new Position(14,  2),
					new Position(14, 14),
					new Position( 2, 14)
				});
				

				
				@Override
				public Position[] drawPoints() {
					return POINTS;
				}
				
				@Override
				public void draw(Point[] points, Graphics2D g) {
					g.setColor(this.color.awt());
					
					int[] x = new int[4];
					int[] y = new int[x.length];
					
					for (byte j = 0; j < POINTS.length; j += x.length) {
						for (byte i = 0; i < x.length; i++) {
							x[i] = points[i+j].x;
							y[i] = points[i+j].y;
						}
						
						g.fillPolygon(x, y, x.length);						
					}
					
				}
				
				@Override
				public Position[] collPoints() {
					return Circle.POINTS;
				}
			};
		}
	}

}
