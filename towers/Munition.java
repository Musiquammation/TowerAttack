package towers;

import gameengine.elements.Element.Ingame;
import gameengine.geometry.pos.Position;
import gameengine.use.Game;
import gameengine.use.GameAction;

public abstract class Munition extends Ingame implements GameAction<Game> {
	private static final long serialVersionUID = 4585751870200049335L;

	public Munition(Position pos) {
		super(pos);
	}

	
	public abstract boolean frame(ServerGame game) throws Throwable;
	
	@Override
	public abstract Position dim();
	
	@Override
	public boolean frame(Game game) throws Throwable {
		if (game instanceof ServerGame)
			return this.frame((ServerGame)game);
		
		return false;
	}
}
