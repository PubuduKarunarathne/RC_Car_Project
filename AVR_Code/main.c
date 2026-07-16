#include <avr/io.h>
#include <util/delay.h>

// System Configuration
#define F_CPU 8000000UL      // 8MHz internal oscillator
#define BAUD 9600
#define MYUBRR F_CPU/16/BAUD-1

// Motor Pin Definitions
#define IN1 PB1   // Left motor forward
#define IN2 PB2   // Left motor backward
#define ENA PB3   // Left motor PWM (OC2A)
#define IN3 PD6   // Right motor forward
#define IN4 PD4   // Right motor backward
#define ENB PD5   // Right motor PWM (OC0B)
#define LED PB0   // Status LED

// Function Prototypes
void USART_Init(unsigned int ubrr);
void PWM_Init(void);
char USART_Read(void);
void motor_forward(uint8_t speed);
void motor_backward(uint8_t speed);
void motor_left(uint8_t speed);
void motor_right(uint8_t speed);
void motor_stop(void);
void blink_led(void);

int main(void)
{
    // Set pins as output
    DDRB |= (1<<IN1) | (1<<IN2) | (1<<ENA) | (1<<LED);
    DDRD |= (1<<IN3) | (1<<IN4) | (1<<ENB);
    
    USART_Init(MYUBRR);   // Initialize Bluetooth
    PWM_Init();           // Initialize PWM for motors
    
    uint8_t speed = 190;  // Default speed (~75%)
    
    while(1)
    {
        char command = USART_Read();   // Read command from app
        blink_led();                   // Visual feedback
        _delay_ms(10);                 // Small delay for stability
        
        // Handle commands
        switch(command)
        {
            case '1': speed = 190; break;   // Low speed
            case '2': speed = 210; break;   // Medium speed
            case '3': speed = 230; break;   // High speed
            case '4': speed = 255; break;   // Full speed
            
            case 'F': motor_forward(speed); break;
            case 'B': motor_backward(speed); break;
            case 'R': motor_left(speed); break;    // Note: R = Left turn (due to wiring)
            case 'L': motor_right(speed); break;   // Note: L = Right turn (due to wiring)
            case 'S': motor_stop(); break;
            
            default: motor_stop(); break;
        }
    }
}

// Initialize Bluetooth (USART)
void USART_Init(unsigned int ubrr)
{
    UBRR0H = (unsigned char)(ubrr >> 8);
    UBRR0L = (unsigned char)ubrr;
    UCSR0B = (1<<RXEN0) | (1<<TXEN0);     // Enable RX and TX
    UCSR0C = (1<<UCSZ01) | (1<<UCSZ00);   // 8-bit data
}

// Initialize PWM for motors
void PWM_Init(void)
{
    // Timer2 - Left Motor (ENA - PB3)
    TCCR2A = (1<<COM2A1) | (1<<WGM21) | (1<<WGM20);  // Fast PWM
    TCCR2B = (1<<CS20);                               // No prescaler
    OCR2A = 0;
    
    // Timer0 - Right Motor (ENB - PD5)
    TCCR0A = (1<<COM0B1) | (1<<WGM01) | (1<<WGM00);  // Fast PWM
    TCCR0B = (1<<CS00);                               // No prescaler
    OCR0B = 0;
}

// Read command from Bluetooth
char USART_Read(void)
{
    while (!(UCSR0A & (1<<RXC0)));   // Wait for data
    return UDR0;
}

// Motor Control Functions
void motor_forward(uint8_t speed)
{
    PORTB = (1<<IN1);
    PORTD = (1<<IN3);
    OCR2A = speed;
    OCR0B = speed;
}

void motor_backward(uint8_t speed)
{
    PORTB = (1<<IN2);
    PORTD = (1<<IN4);
    OCR2A = speed;
    OCR0B = speed;
}

void motor_left(uint8_t speed)
{
    PORTB = (1<<IN2);   // Left backward
    PORTD = (1<<IN3);   // Right forward
    OCR2A = speed;
    OCR0B = speed;
}

void motor_right(uint8_t speed)
{
    PORTB = (1<<IN1);   // Left forward
    PORTD = (1<<IN4);   // Right backward
    OCR2A = speed;
    OCR0B = speed;
}

void motor_stop(void)
{
    PORTB &= ~((1<<IN1) | (1<<IN2));
    PORTD &= ~((1<<IN3) | (1<<IN4));
    OCR2A = 0;
    OCR0B = 0;
}

void blink_led(void)
{
    PORTB |= (1<<LED);
    _delay_ms(10);
    PORTB &= ~(1<<LED);
    _delay_ms(10);
}