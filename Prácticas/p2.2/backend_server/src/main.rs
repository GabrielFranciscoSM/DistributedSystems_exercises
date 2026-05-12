use std::f64;

// Archivo generado por Thrift
mod calculator;

use calculator::{CalculatorBackendSyncHandler, CalculatorBackendSyncProcessor, Operands};
use thrift::protocol::{TBinaryInputProtocolFactory, TBinaryOutputProtocolFactory};
use thrift::server::TServer;
use thrift::transport::{TBufferedReadTransportFactory, TBufferedWriteTransportFactory};
use thrift::OrderedFloat;

// Estructura que implementará el trait
struct CalculadoraBackendHandler;

// Implementación del Trait del Backend
impl CalculatorBackendSyncHandler for CalculadoraBackendHandler {
    fn handle_add(&self, ops: Operands) -> thrift::Result<OrderedFloat<f64>> {
        let op1 = ops.op1.unwrap_or(OrderedFloat(0.0)).0;
        let op2 = ops.op2.unwrap_or(OrderedFloat(0.0)).0;
        println!("Rust Backend: sumando {} + {}", op1, op2);
        Ok(OrderedFloat(op1 + op2))
    }

    fn handle_sub(&self, ops: Operands) -> thrift::Result<OrderedFloat<f64>> {
        let op1 = ops.op1.unwrap_or(OrderedFloat(0.0)).0;
        let op2 = ops.op2.unwrap_or(OrderedFloat(0.0)).0;
        println!("Rust Backend: restando {} - {}", op1, op2);
        Ok(OrderedFloat(op1 - op2))
    }

    fn handle_mul(&self, ops: Operands) -> thrift::Result<OrderedFloat<f64>> {
        let op1 = ops.op1.unwrap_or(OrderedFloat(0.0)).0;
        let op2 = ops.op2.unwrap_or(OrderedFloat(0.0)).0;
        println!("Rust Backend: multiplicando {} * {}", op1, op2);
        Ok(OrderedFloat(op1 * op2))
    }

    fn handle_div(&self, ops: Operands) -> thrift::Result<OrderedFloat<f64>> {
        let op1 = ops.op1.unwrap_or(OrderedFloat(0.0)).0;
        let op2 = ops.op2.unwrap_or(OrderedFloat(0.0)).0;
        println!("Rust Backend: dividiendo {} / {}", op1, op2);
        if op2 == 0.0 {
            return Err(thrift::Error::Application(
                thrift::ApplicationError::new(
                    thrift::ApplicationErrorKind::Unknown,
                    "Division by zero",
                ),
            ));
        }
        Ok(OrderedFloat(op1 / op2))
    }

    fn handle_pow(&self, ops: Operands) -> thrift::Result<OrderedFloat<f64>> {
        let op1 = ops.op1.unwrap_or(OrderedFloat(0.0)).0;
        let op2 = ops.op2.unwrap_or(OrderedFloat(0.0)).0;
        println!("Rust Backend: potencia {} ^ {}", op1, op2);
        Ok(OrderedFloat(op1.powf(op2)))
    }

    fn handle_sqr_root(&self, op: OrderedFloat<f64>) -> thrift::Result<OrderedFloat<f64>> {
        let op_val = op.0;
        println!("Rust Backend: raiz cuadrada de {}", op_val);
        if op_val < 0.0 {
            return Err(thrift::Error::Application(
                thrift::ApplicationError::new(
                    thrift::ApplicationErrorKind::Unknown,
                    "Square root of negative number",
                ),
            ));
        }
        Ok(OrderedFloat(op_val.sqrt()))
    }

    fn handle_log(&self, op: OrderedFloat<f64>) -> thrift::Result<OrderedFloat<f64>> {
        let op_val = op.0;
        println!("Rust Backend: log10 de {}", op_val);
        if op_val <= 0.0 {
            return Err(thrift::Error::Application(
                thrift::ApplicationError::new(
                    thrift::ApplicationErrorKind::Unknown,
                    "Log of non-positive number",
                ),
            ));
        }
        Ok(OrderedFloat(op_val.log10()))
    }

    fn handle_sin(&self, op: OrderedFloat<f64>) -> thrift::Result<OrderedFloat<f64>> {
        let op_val = op.0;
        println!("Rust Backend: sin({})", op_val);
        Ok(OrderedFloat(op_val.sin()))
    }

    fn handle_cos(&self, op: OrderedFloat<f64>) -> thrift::Result<OrderedFloat<f64>> {
        let op_val = op.0;
        println!("Rust Backend: cos({})", op_val);
        Ok(OrderedFloat(op_val.cos()))
    }

    fn handle_tan(&self, op: OrderedFloat<f64>) -> thrift::Result<OrderedFloat<f64>> {
        let op_val = op.0;
        println!("Rust Backend: tan({})", op_val);
        Ok(OrderedFloat(op_val.tan()))
    }

    fn handle_area_circle(&self, radius: OrderedFloat<f64>) -> thrift::Result<OrderedFloat<f64>> {
        let r = radius.0;
        println!("Rust Backend: area_circle(radius={})", r);
        if r < 0.0 {
            return Err(thrift::Error::Application(
                thrift::ApplicationError::new(
                    thrift::ApplicationErrorKind::Unknown,
                    "Radius cannot be negative",
                ),
            ));
        }
        Ok(OrderedFloat(f64::consts::PI * r * r))
    }

    fn handle_area_triangle(&self, base_height: Operands) -> thrift::Result<OrderedFloat<f64>> {
        let base = base_height.op1.unwrap_or(OrderedFloat(0.0)).0;
        let height = base_height.op2.unwrap_or(OrderedFloat(0.0)).0;
        println!("Rust Backend: area_triangle(base={}, height={})", base, height);
        if base < 0.0 || height < 0.0 {
            return Err(thrift::Error::Application(
                thrift::ApplicationError::new(
                    thrift::ApplicationErrorKind::Unknown,
                    "Base and height must be non-negative",
                ),
            ));
        }
        Ok(OrderedFloat((base * height) / 2.0))
    }

    fn handle_area_square(&self, side: OrderedFloat<f64>) -> thrift::Result<OrderedFloat<f64>> {
        let s = side.0;
        println!("Rust Backend: area_square(side={})", s);
        if s < 0.0 {
            return Err(thrift::Error::Application(
                thrift::ApplicationError::new(
                    thrift::ApplicationErrorKind::Unknown,
                    "Side cannot be negative",
                ),
            ));
        }
        Ok(OrderedFloat(s * s))
    }
}

fn main() {
    let handler = CalculadoraBackendHandler;
    let processor = CalculatorBackendSyncProcessor::new(handler);

    let i_tran_fact = TBufferedReadTransportFactory::new();
    let i_prot_fact = TBinaryInputProtocolFactory::new();
    let o_tran_fact = TBufferedWriteTransportFactory::new();
    let o_prot_fact = TBinaryOutputProtocolFactory::new();

    let mut server = TServer::new(
        i_tran_fact,
        i_prot_fact,
        o_tran_fact,
        o_prot_fact,
        processor,
        10, // número de hilos del threadpool
    );

    let listen_address = "127.0.0.1:9091";
    println!("Iniciando Servidor Backend Rust en {}", listen_address);
    match server.listen(listen_address) {
        Ok(_) => println!("El servidor se ha detenido"),
        Err(e) => println!("Error al iniciar el servidor: {}", e),
    }
}
