package com.searchevo.miuix.data;

import android.os.Binder;
import android.os.Bundle;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;

/** Binder contract used by the Shizuku UserService process. */
public interface IShizukuShellService extends IInterface {
    Bundle execute(String command, long timeoutMs) throws RemoteException;

    void destroy() throws RemoteException;

    abstract class Stub extends Binder implements IShizukuShellService {
        private static final String DESCRIPTOR = "com.searchevo.miuix.data.IShizukuShellService";
        private static final int TRANSACTION_EXECUTE = 1;
        private static final int TRANSACTION_DESTROY = 16777114;

        public Stub() {
            attachInterface(this, DESCRIPTOR);
        }

        public static IShizukuShellService asInterface(IBinder binder) {
            if (binder == null) return null;
            IInterface local = binder.queryLocalInterface(DESCRIPTOR);
            if (local instanceof IShizukuShellService) return (IShizukuShellService) local;
            return new Proxy(binder);
        }

        @Override
        public IBinder asBinder() {
            return this;
        }

        @Override
        protected boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
            if (code == INTERFACE_TRANSACTION) {
                reply.writeString(DESCRIPTOR);
                return true;
            }
            if (code == TRANSACTION_EXECUTE) {
                data.enforceInterface(DESCRIPTOR);
                Bundle result = execute(data.readString(), data.readLong());
                reply.writeNoException();
                if (result == null) {
                    reply.writeInt(0);
                } else {
                    reply.writeInt(1);
                    result.writeToParcel(reply, 0);
                }
                return true;
            }
            if (code == TRANSACTION_DESTROY) {
                destroy();
                return true;
            }
            return super.onTransact(code, data, reply, flags);
        }

        private static final class Proxy implements IShizukuShellService {
            private final IBinder remote;

            Proxy(IBinder remote) {
                this.remote = remote;
            }

            @Override
            public IBinder asBinder() {
                return remote;
            }

            @Override
            public Bundle execute(String command, long timeoutMs) throws RemoteException {
                Parcel data = Parcel.obtain();
                Parcel reply = Parcel.obtain();
                try {
                    data.writeInterfaceToken(DESCRIPTOR);
                    data.writeString(command);
                    data.writeLong(timeoutMs);
                    remote.transact(TRANSACTION_EXECUTE, data, reply, 0);
                    reply.readException();
                    return reply.readInt() != 0 ? Bundle.CREATOR.createFromParcel(reply) : null;
                } finally {
                    reply.recycle();
                    data.recycle();
                }
            }

            @Override
            public void destroy() throws RemoteException {
                Parcel data = Parcel.obtain();
                try {
                    data.writeInterfaceToken(DESCRIPTOR);
                    remote.transact(TRANSACTION_DESTROY, data, null, IBinder.FLAG_ONEWAY);
                } finally {
                    data.recycle();
                }
            }
        }
    }
}
