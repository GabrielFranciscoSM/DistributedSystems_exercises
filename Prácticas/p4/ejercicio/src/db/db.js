import { MongoClient } from 'mongodb';

export async function conectarDB() {
  const mongoUrl = process.env.MONGO_URL || 'mongodb://localhost:27017/';
  const dbName = process.env.MONGO_DB_NAME || 'domotica';
  const eventosCollection = process.env.MONGO_EVENTOS_COLLECTION || 'eventos';

  const db = await MongoClient.connect(mongoUrl);
  const dbo = db.db(dbName);
  return {
    eventos: dbo.collection(eventosCollection),
    close: () => db.close()
  };
}
