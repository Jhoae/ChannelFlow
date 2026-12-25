package com.channelflow;

import java.sql.Connection;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.executor.statement.StatementHandler;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.plugin.Interceptor;
import org.apache.ibatis.plugin.Intercepts;
import org.apache.ibatis.plugin.Invocation;
import org.apache.ibatis.plugin.Signature;

// Registered only in S01IntegrationTest, never in the application context of the product JAR.
@Intercepts({
        @Signature(type = Executor.class, method = "update", args = {MappedStatement.class, Object.class}),
        @Signature(type = StatementHandler.class, method = "prepare", args = {Connection.class, Integer.class})
})
final class SqlProbe implements Interceptor {
    private static final String ROOM = "com.channelflow.room.RoomMapper.";
    final AtomicInteger prepared = new AtomicInteger();
    final AtomicBoolean failAfterMembers = new AtomicBoolean();
    final Set<Connection> connections = ConcurrentHashMap.newKeySet();
    volatile CyclicBarrier beforePair;

    @Override
    public Object intercept(Invocation call) throws Throwable {
        if (call.getTarget() instanceof StatementHandler) {
            prepared.incrementAndGet();
            return call.proceed();
        }

        String id = ((MappedStatement) call.getArgs()[0]).getId();
        CyclicBarrier gate = beforePair;
        if (gate != null && id.equals(ROOM + "insertPair")) {
            // Both independent transactions have inserted their own uncommitted room.
            Executor executor = (Executor) call.getTarget();
            connections.add(executor.getTransaction().getConnection());
            gate.await(10, TimeUnit.SECONDS);
        }

        Object affected = call.proceed();
        if (id.equals(ROOM + "insertMembers") && failAfterMembers.compareAndSet(true, false)) {
            throw new IllegalStateException("S01 test: fail after member write");
        }
        return affected;
    }
}
