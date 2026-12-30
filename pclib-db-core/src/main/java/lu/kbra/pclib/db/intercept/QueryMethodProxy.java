package lu.kbra.pclib.db.intercept;

public interface QueryMethodProxy {

	QueryMethodDispatcher getQueryMethodDispatcher();

	void setQueryMethodDispatcher(QueryMethodDispatcher dispatcher);
}
