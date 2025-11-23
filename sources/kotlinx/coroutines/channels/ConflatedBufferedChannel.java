package kotlinx.coroutines.channels;

import kotlin.ExceptionsKt;
import kotlin.Metadata;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlin.coroutines.jvm.internal.Boxing;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Reflection;
import kotlinx.coroutines.channels.ChannelResult;
import kotlinx.coroutines.internal.OnUndeliveredElementKt;
import kotlinx.coroutines.internal.UndeliveredElementException;
import kotlinx.coroutines.selects.SelectInstance;

@Metadata(d1 = {"\u0000F\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\b\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\u0010\u0002\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0010\u000b\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u0000\n\u0002\b\u0007\n\u0002\u0018\u0002\n\u0002\b\u000b\b\u0010\u0018\u0000*\u0004\b\u0000\u0010\u00012\b\u0012\u0004\u0012\u0002H\u00010\u0002B9\u0012\u0006\u0010\u0003\u001a\u00020\u0004\u0012\u0006\u0010\u0005\u001a\u00020\u0006\u0012\"\b\u0002\u0010\u0007\u001a\u001c\u0012\u0004\u0012\u00028\u0000\u0012\u0004\u0012\u00020\t\u0018\u00010\bj\n\u0012\u0004\u0012\u00028\u0000\u0018\u0001`\n¢\u0006\u0002\u0010\u000bJ\u001e\u0010\u000f\u001a\u00020\t2\n\u0010\u0010\u001a\u0006\u0012\u0002\b\u00030\u00112\b\u0010\u0012\u001a\u0004\u0018\u00010\u0013H\u0014J\u0019\u0010\u0014\u001a\u00020\t2\u0006\u0010\u0012\u001a\u00028\u0000H@ø\u0001\u0000¢\u0006\u0002\u0010\u0015J\u001b\u0010\u0016\u001a\u00020\r2\u0006\u0010\u0012\u001a\u00028\u0000H@ø\u0001\u0000¢\u0006\u0004\b\u0017\u0010\u0015J\r\u0010\u0018\u001a\u00020\rH\u0010¢\u0006\u0002\b\u0019J&\u0010\u001a\u001a\b\u0012\u0004\u0012\u00020\t0\u001b2\u0006\u0010\u0012\u001a\u00028\u0000H\u0016ø\u0001\u0001ø\u0001\u0002ø\u0001\u0000¢\u0006\u0004\b\u001c\u0010\u001dJ.\u0010\u001e\u001a\b\u0012\u0004\u0012\u00020\t0\u001b2\u0006\u0010\u0012\u001a\u00028\u00002\u0006\u0010\u001f\u001a\u00020\rH\u0002ø\u0001\u0001ø\u0001\u0002ø\u0001\u0000¢\u0006\u0004\b \u0010!J&\u0010\"\u001a\b\u0012\u0004\u0012\u00020\t0\u001b2\u0006\u0010\u0012\u001a\u00028\u0000H\u0002ø\u0001\u0001ø\u0001\u0002ø\u0001\u0000¢\u0006\u0004\b#\u0010\u001dJ.\u0010$\u001a\b\u0012\u0004\u0012\u00020\t0\u001b2\u0006\u0010\u0012\u001a\u00028\u00002\u0006\u0010\u001f\u001a\u00020\rH\u0002ø\u0001\u0001ø\u0001\u0002ø\u0001\u0000¢\u0006\u0004\b%\u0010!R\u000e\u0010\u0003\u001a\u00020\u0004X\u0004¢\u0006\u0002\n\u0000R\u0014\u0010\f\u001a\u00020\r8TX\u0004¢\u0006\u0006\u001a\u0004\b\f\u0010\u000eR\u000e\u0010\u0005\u001a\u00020\u0006X\u0004¢\u0006\u0002\n\u0000\u0002\u000f\n\u0002\b\u0019\n\u0002\b!\n\u0005\b¡\u001e0\u0001¨\u0006&"}, d2 = {"Lkotlinx/coroutines/channels/ConflatedBufferedChannel;", "E", "Lkotlinx/coroutines/channels/BufferedChannel;", "capacity", "", "onBufferOverflow", "Lkotlinx/coroutines/channels/BufferOverflow;", "onUndeliveredElement", "Lkotlin/Function1;", "", "Lkotlinx/coroutines/internal/OnUndeliveredElement;", "(ILkotlinx/coroutines/channels/BufferOverflow;Lkotlin/jvm/functions/Function1;)V", "isConflatedDropOldest", "", "()Z", "registerSelectForSend", "select", "Lkotlinx/coroutines/selects/SelectInstance;", "element", "", "send", "(Ljava/lang/Object;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;", "sendBroadcast", "sendBroadcast$kotlinx_coroutines_core", "shouldSendSuspend", "shouldSendSuspend$kotlinx_coroutines_core", "trySend", "Lkotlinx/coroutines/channels/ChannelResult;", "trySend-JP2dKIU", "(Ljava/lang/Object;)Ljava/lang/Object;", "trySendDropLatest", "isSendOp", "trySendDropLatest-Mj0NB7M", "(Ljava/lang/Object;Z)Ljava/lang/Object;", "trySendDropOldest", "trySendDropOldest-JP2dKIU", "trySendImpl", "trySendImpl-Mj0NB7M", "kotlinx-coroutines-core"}, k = 1, mv = {1, 8, 0}, xi = 48)
/* compiled from: ConflatedBufferedChannel.kt */
public class ConflatedBufferedChannel<E> extends BufferedChannel<E> {
    private final int capacity;
    private final BufferOverflow onBufferOverflow;

    public Object send(E e, Continuation<? super Unit> continuation) {
        return send$suspendImpl(this, e, continuation);
    }

    public Object sendBroadcast$kotlinx_coroutines_core(E e, Continuation<? super Boolean> continuation) {
        return sendBroadcast$suspendImpl(this, e, continuation);
    }

    /* JADX INFO: this call moved to the top of the method (can break code semantics) */
    public /* synthetic */ ConflatedBufferedChannel(int i, BufferOverflow bufferOverflow, Function1 function1, int i2, DefaultConstructorMarker defaultConstructorMarker) {
        this(i, bufferOverflow, (i2 & 4) != 0 ? null : function1);
    }

    public ConflatedBufferedChannel(int capacity2, BufferOverflow onBufferOverflow2, Function1<? super E, Unit> onUndeliveredElement) {
        super(capacity2, onUndeliveredElement);
        this.capacity = capacity2;
        this.onBufferOverflow = onBufferOverflow2;
        boolean z = false;
        if (this.onBufferOverflow != BufferOverflow.SUSPEND) {
            if (!(this.capacity >= 1 ? true : z)) {
                throw new IllegalArgumentException(("Buffered channel capacity must be at least 1, but " + this.capacity + " was specified").toString());
            }
            return;
        }
        throw new IllegalArgumentException(("This implementation does not support suspension for senders, use " + Reflection.getOrCreateKotlinClass(BufferedChannel.class).getSimpleName() + " instead").toString());
    }

    /* access modifiers changed from: protected */
    public boolean isConflatedDropOldest() {
        return this.onBufferOverflow == BufferOverflow.DROP_OLDEST;
    }

    static /* synthetic */ <E> Object send$suspendImpl(ConflatedBufferedChannel<E> $this, E element, Continuation<? super Unit> $completion) {
        UndeliveredElementException it;
        Object $this$onClosed_u2dWpGqRn0$iv = $this.m1813trySendImplMj0NB7M(element, true);
        if (!($this$onClosed_u2dWpGqRn0$iv instanceof ChannelResult.Closed)) {
            return Unit.INSTANCE;
        }
        Throwable r2 = ChannelResult.m1798exceptionOrNullimpl($this$onClosed_u2dWpGqRn0$iv);
        Function1 function1 = $this.onUndeliveredElement;
        if (function1 == null || (it = OnUndeliveredElementKt.callUndeliveredElementCatchingException$default(function1, element, (UndeliveredElementException) null, 2, (Object) null)) == null) {
            throw $this.getSendException();
        }
        ExceptionsKt.addSuppressed(it, $this.getSendException());
        throw it;
    }

    static /* synthetic */ <E> Object sendBroadcast$suspendImpl(ConflatedBufferedChannel<E> $this, E element, Continuation<? super Boolean> $completion) {
        Object $this$onSuccess_u2dWpGqRn0$iv = $this.m1813trySendImplMj0NB7M(element, true);
        if ($this$onSuccess_u2dWpGqRn0$iv instanceof ChannelResult.Failed) {
            return Boxing.boxBoolean(false);
        }
        Unit unit = (Unit) $this$onSuccess_u2dWpGqRn0$iv;
        return Boxing.boxBoolean(true);
    }

    /* renamed from: trySend-JP2dKIU  reason: not valid java name */
    public Object m1814trySendJP2dKIU(E element) {
        return m1813trySendImplMj0NB7M(element, false);
    }

    /* renamed from: trySendImpl-Mj0NB7M  reason: not valid java name */
    private final Object m1813trySendImplMj0NB7M(E element, boolean isSendOp) {
        if (this.onBufferOverflow == BufferOverflow.DROP_LATEST) {
            return m1811trySendDropLatestMj0NB7M(element, isSendOp);
        }
        return m1812trySendDropOldestJP2dKIU(element);
    }

    /* renamed from: trySendDropLatest-Mj0NB7M  reason: not valid java name */
    private final Object m1811trySendDropLatestMj0NB7M(E element, boolean isSendOp) {
        Function1 function1;
        UndeliveredElementException it;
        Object result = super.m1786trySendJP2dKIU(element);
        if (ChannelResult.m1804isSuccessimpl(result) || ChannelResult.m1802isClosedimpl(result)) {
            return result;
        }
        if (!isSendOp || (function1 = this.onUndeliveredElement) == null || (it = OnUndeliveredElementKt.callUndeliveredElementCatchingException$default(function1, element, (UndeliveredElementException) null, 2, (Object) null)) == null) {
            return ChannelResult.Companion.m1809successJP2dKIU(Unit.INSTANCE);
        }
        throw it;
    }

    /* JADX WARNING: Code restructure failed: missing block: B:36:0x00f8, code lost:
        r2 = r15;
        r1 = r17;
     */
    /* renamed from: trySendDropOldest-JP2dKIU  reason: not valid java name */
    /* Code decompiled incorrectly, please refer to instructions dump. */
    private final java.lang.Object m1812trySendDropOldestJP2dKIU(E r20) {
        /*
            r19 = this;
            r0 = r19
            kotlinx.coroutines.internal.Symbol r1 = kotlinx.coroutines.channels.BufferedChannelKt.BUFFERED
            r8 = r1
            r1 = 0
            java.util.concurrent.atomic.AtomicReferenceFieldUpdater r2 = kotlinx.coroutines.channels.BufferedChannel.sendSegment$FU
            r3 = r0
            kotlinx.coroutines.channels.BufferedChannel r3 = (kotlinx.coroutines.channels.BufferedChannel) r3
            java.lang.Object r2 = r2.get(r3)
            kotlinx.coroutines.channels.ChannelSegment r2 = (kotlinx.coroutines.channels.ChannelSegment) r2
        L_0x0015:
            java.util.concurrent.atomic.AtomicLongFieldUpdater r3 = kotlinx.coroutines.channels.BufferedChannel.sendersAndCloseStatus$FU
            r4 = r0
            kotlinx.coroutines.channels.BufferedChannel r4 = (kotlinx.coroutines.channels.BufferedChannel) r4
            long r10 = r3.getAndIncrement(r4)
            r3 = r10
            r5 = 0
            r6 = 1152921504606846975(0xfffffffffffffff, double:1.2882297539194265E-231)
            long r6 = r6 & r3
            r3 = r0
            kotlinx.coroutines.channels.BufferedChannel r3 = (kotlinx.coroutines.channels.BufferedChannel) r3
            boolean r9 = r3.isClosedForSend0(r10)
            int r3 = kotlinx.coroutines.channels.BufferedChannelKt.SEGMENT_SIZE
            long r3 = (long) r3
            long r12 = r6 / r3
            int r3 = kotlinx.coroutines.channels.BufferedChannelKt.SEGMENT_SIZE
            long r3 = (long) r3
            long r3 = r6 % r3
            int r4 = (int) r3
            long r14 = r2.id
            int r3 = (r14 > r12 ? 1 : (r14 == r12 ? 0 : -1))
            if (r3 == 0) goto L_0x005b
            r3 = r0
            kotlinx.coroutines.channels.BufferedChannel r3 = (kotlinx.coroutines.channels.BufferedChannel) r3
            kotlinx.coroutines.channels.ChannelSegment r3 = r3.findSegmentSend(r12, r2)
            if (r3 != 0) goto L_0x0059
            if (r9 == 0) goto L_0x0058
            r3 = 0
            kotlinx.coroutines.channels.ChannelResult$Companion r5 = kotlinx.coroutines.channels.ChannelResult.Companion
            java.lang.Throwable r14 = r0.getSendException()
            java.lang.Object r5 = r5.m1807closedJP2dKIU(r14)
            return r5
        L_0x0058:
            goto L_0x0015
        L_0x0059:
            r2 = r3
            goto L_0x005c
        L_0x005b:
            r3 = r2
        L_0x005c:
            r2 = r0
            kotlinx.coroutines.channels.BufferedChannel r2 = (kotlinx.coroutines.channels.BufferedChannel) r2
            r5 = r20
            int r2 = r2.updateCellSend(r3, r4, r5, r6, r8, r9)
            switch(r2) {
                case 0: goto L_0x00ee;
                case 1: goto L_0x00df;
                case 2: goto L_0x009f;
                case 3: goto L_0x0091;
                case 4: goto L_0x0077;
                case 5: goto L_0x006f;
                default: goto L_0x0068;
            }
        L_0x0068:
            r17 = r1
            r15 = r3
            r16 = r4
            goto L_0x00f8
        L_0x006f:
            r3.cleanPrev()
            r17 = r1
            r15 = r3
            goto L_0x00f8
        L_0x0077:
            r2 = r0
            kotlinx.coroutines.channels.BufferedChannel r2 = (kotlinx.coroutines.channels.BufferedChannel) r2
            long r14 = r2.getReceiversCounter$kotlinx_coroutines_core()
            int r2 = (r6 > r14 ? 1 : (r6 == r14 ? 0 : -1))
            if (r2 >= 0) goto L_0x0085
            r3.cleanPrev()
        L_0x0085:
            r2 = 0
            kotlinx.coroutines.channels.ChannelResult$Companion r5 = kotlinx.coroutines.channels.ChannelResult.Companion
            java.lang.Throwable r14 = r0.getSendException()
            java.lang.Object r5 = r5.m1807closedJP2dKIU(r14)
            return r5
        L_0x0091:
            r2 = 0
            java.lang.IllegalStateException r5 = new java.lang.IllegalStateException
            java.lang.String r14 = "unexpected"
            java.lang.String r14 = r14.toString()
            r5.<init>(r14)
            throw r5
        L_0x009f:
            if (r9 == 0) goto L_0x00b0
            r3.onSlotCleaned()
            r2 = 0
            kotlinx.coroutines.channels.ChannelResult$Companion r5 = kotlinx.coroutines.channels.ChannelResult.Companion
            java.lang.Throwable r14 = r0.getSendException()
            java.lang.Object r5 = r5.m1807closedJP2dKIU(r14)
            return r5
        L_0x00b0:
            boolean r2 = r8 instanceof kotlinx.coroutines.Waiter
            if (r2 == 0) goto L_0x00b8
            r2 = r8
            kotlinx.coroutines.Waiter r2 = (kotlinx.coroutines.Waiter) r2
            goto L_0x00b9
        L_0x00b8:
            r2 = 0
        L_0x00b9:
            if (r2 == 0) goto L_0x00c1
            r5 = r0
            kotlinx.coroutines.channels.BufferedChannel r5 = (kotlinx.coroutines.channels.BufferedChannel) r5
            r5.prepareSenderForSuspension(r2, r3, r4)
        L_0x00c1:
            r2 = r3
            r5 = r4
            r14 = 0
            r15 = r3
            r16 = r4
            long r3 = r2.id
            r17 = r1
            int r1 = kotlinx.coroutines.channels.BufferedChannelKt.SEGMENT_SIZE
            r18 = r2
            long r1 = (long) r1
            long r3 = r3 * r1
            long r1 = (long) r5
            long r3 = r3 + r1
            r0.dropFirstElementUntilTheSpecifiedCellIsInTheBuffer(r3)
            kotlinx.coroutines.channels.ChannelResult$Companion r1 = kotlinx.coroutines.channels.ChannelResult.Companion
            kotlin.Unit r2 = kotlin.Unit.INSTANCE
            java.lang.Object r1 = r1.m1809successJP2dKIU(r2)
            return r1
        L_0x00df:
            r17 = r1
            r15 = r3
            r16 = r4
            r1 = 0
        L_0x00e5:
            kotlinx.coroutines.channels.ChannelResult$Companion r2 = kotlinx.coroutines.channels.ChannelResult.Companion
            kotlin.Unit r3 = kotlin.Unit.INSTANCE
            java.lang.Object r2 = r2.m1809successJP2dKIU(r3)
            return r2
        L_0x00ee:
            r17 = r1
            r15 = r3
            r16 = r4
            r15.cleanPrev()
            r1 = 0
            goto L_0x00e5
        L_0x00f8:
            r2 = r15
            r1 = r17
            goto L_0x0015
        */
        throw new UnsupportedOperationException("Method not decompiled: kotlinx.coroutines.channels.ConflatedBufferedChannel.m1812trySendDropOldestJP2dKIU(java.lang.Object):java.lang.Object");
    }

    /* access modifiers changed from: protected */
    public void registerSelectForSend(SelectInstance<?> select, Object element) {
        Object $this$onSuccess_u2dWpGqRn0$iv = m1814trySendJP2dKIU(element);
        if (!($this$onSuccess_u2dWpGqRn0$iv instanceof ChannelResult.Failed)) {
            Unit unit = (Unit) $this$onSuccess_u2dWpGqRn0$iv;
            select.selectInRegistrationPhase(Unit.INSTANCE);
        } else if ($this$onSuccess_u2dWpGqRn0$iv instanceof ChannelResult.Closed) {
            Throwable r4 = ChannelResult.m1798exceptionOrNullimpl($this$onSuccess_u2dWpGqRn0$iv);
            select.selectInRegistrationPhase(BufferedChannelKt.getCHANNEL_CLOSED());
        } else {
            throw new IllegalStateException("unreachable".toString());
        }
    }

    public boolean shouldSendSuspend$kotlinx_coroutines_core() {
        return false;
    }
}
