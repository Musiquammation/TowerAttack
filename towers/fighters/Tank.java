package towers.fighters;

import java.awt.Graphics2D;
import java.util.ArrayList;

import gameengine.GameEngine;
import gameengine.drawing.Color;
import gameengine.elements.List.Stat;
import gameengine.geometry.pos.Point;
import gameengine.geometry.pos.Position;
import gameengine.shapes.Circle;
import gameengine.shapes.Shape;
import towers.Fighter;
import towers.ServerGame;
import towers.net.elements.ServTower;

public class Tank extends Fighter<Tank.TankDecl> {
	private static final long serialVersionUID = 4116488785360194215L;
	
	public static final float
		MANA_PRICE = 30_000, // 30_000
		LIFE = 20_000,
		ENEMY_SEARCH_RADIUS = Fighter.LARGE_RADIUS,
		SPEED = Fighter.SLOW_SPEED;

	public static final TankDecl DECLARATION = new TankDecl();
	
	
	public Tank(ServTower tower, boolean player, TankDecl declarator, float upgrade) {
		super(tower, player, declarator, upgrade);
	}

	@Override
	public Shape[] colorDraw(Color color) {
		return new Shape[] {Circle.newFull(color)};
	}

	@Override
	public Position dim() {
		return new Position(Fighter.BIG, Fighter.BIG);
	}

	@SuppressWarnings("unchecked")
	private void attack(boolean isTower, ServerGame game) {
		this.moveTo(isTower ? this.towerTarget : this.target, game.speed * this.speed, 4);
		
		for (Fighter<?> i : (ArrayList<Fighter<?>>) game.engine.getElements(Fighter.class)) {
			if (i.player != this.player && GameEngine.collision(i, this)) {
				i.hitBy(this.declarator.damages * game.speed, this);
			}
		}
		
		for (ServTower i : (ArrayList<ServTower>) game.engine.getElements(ServTower.class)) {
			if (i.player != this.player && GameEngine.collision(i, this)) {
				i.hitBy(this.declarator.damages * game.speed, game);
			}
		}
	}
	
	@Override
	public void toTarget(ServerGame game) throws Throwable {
		attack(false, game);
	}

	@Override
	public void toTower(ServerGame game) throws Throwable {
		attack(true, game);
	}
	
	
	public static class TankDecl extends Fighter.FighterDecl<Tank> {
		private static final long serialVersionUID = 2151253690662755237L;

		@Stat("damages per frame")
		public float damages = .1f;
		
		public TankDecl() {
			super(LIFE, SPEED, MANA_PRICE, ENEMY_SEARCH_RADIUS);
		}

		@Override
		public String name() {
			return Tank.class.getSimpleName();
		}
		
		@Override
		public Tank generate(ServTower tower, float upgrade) throws CloneNotSupportedException {
			return new Tank(tower, tower.player, this, upgrade);
		}
		
		@Override
		public Shape drawnShape(Color color) {
			return new Shape(color) {
				private static final long serialVersionUID = 3877304013617196751L;
				
				private static final Position[] POINTS = Fighter.wellPlace(new Position[] {
					// heart
					new Position( 8, 15),
					new Position( 2,  8),
					new Position( 4,  6),
					new Position( 6,  6),
					new Position( 8,  8),
					new Position(10,  6),
					new Position(12,  6),
					new Position(14,  8),
					
					// Bottom Shield
					new Position( 2,  6),
					new Position( 4,  4),
					new Position(12,  4),
					new Position(14,  6),
					new Position(14,  5),
					new Position(12,  3),
					new Position( 4,  3),
					new Position( 2,  5),
					
					// Top Shield
					new Position( 2,  4),
					new Position( 4,  2),
					new Position(12,  2),
					new Position(14,  4),
					new Position(14,  3),
					new Position(12,  1),
					new Position( 4,  1),
					new Position( 2,  3),
				});
				
				
				@Override
				public Position[] drawPoints() {
					return POINTS;
				}
				
				@Override
				public void draw(Point[] points, Graphics2D g) {
					g.setColor(this.color.awt());
					
					// heart
					int[] x = new int[8];
					int[] y = new int[x.length];
					
					for (byte i = 0; i < x.length; i++) {
						x[i] = points[i].x;
						y[i] = points[i].y;
					}
					
					g.fillPolygon(x, y, x.length);
					
					
					// bottom shield
					x = new int[8];
					y = new int[x.length];
					
					for (byte i = 0; i < x.length; i++) {
						x[i] = points[i+8].x;
						y[i] = points[i+8].y;
					}
					
					g.fillPolygon(x, y, x.length);
					
					// top shield
					for (byte i = 0; i < x.length; i++) {
						x[i] = points[i+16].x;
						y[i] = points[i+16].y;
					}
					
					g.fillPolygon(x, y, x.length);
					
				}
				
				@Override
				public Position[] collPoints() {
					return Circle.POINTS;
				}
			};
		}

		
	}
	
}



