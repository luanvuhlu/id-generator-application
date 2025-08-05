# ID Generator Application

A Spring Boot microservice application designed to run on Kubernetes with load balancing, health checks, metrics, and auto-scaling capabilities.

## How Id Generator Works

### UUID Generation (Most simple)
The application generates UUIDs using Java's built-in `java.util.UUID` class, ensuring globally unique identifiers.
**Pros**:
- Universally unique
- No coordination needed across instances
- Suitable for distributed systems
**Cons**:
- Not sequential, which can lead to fragmentation in databases
- Not really unique in a strict sense, but practically so

### Sequential ID Generation (Less recommended)
The application can generate sequential IDs using a simple counter stored in memory or a database.
**Pros**:
- Sequential, which is better for database indexing
- Easier to read and understand
**Cons**:
- Hardly unique across instances unless a distributed counter is used
- Requires coordination to ensure uniqueness

### Concatenation ID Generation (Recommended)
The application can generate IDs by concatenating epoch time, server ID and a counter. The format is `epochTime-serverId-counter`, which ensures uniqueness across instances. Counters are reset periodically to avoid overflow.
**Pros**:
- Combines timestamp, server ID, and counter for uniqueness
- Provides a readable format
- Sequentially ordered
- Scalable across multiple instances
**Cons**:
- Requires careful management of counters, server ID
- Can lead to larger ID sizes

## Prerequisites

### For Development
- Java 17+
- Maven 3.6+
- Docker Desktop
- kubectl
- WSL2 (Windows)

## Testing the Application

### Local Testing
```bash
# Test UUID generation
curl http://localhost:8080/api/v1/ids/uuid

# Test sequential ID
curl http://localhost:8080/api/v1/ids/sequential

# Test health endpoint
curl http://localhost:8080/actuator/health
```

### Kubernetes Testing
```bash
# Port forward to test locally
kubectl port-forward svc/id-generator-service 8080:80 -n development

# Test the service (in another terminal)
curl http://localhost:8080/api/v1/ids/uuid

# Or test via ingress (if configured)
# Add to /etc/hosts: 127.0.0.1 id-generator.local
curl -H "Host: id-generator.local" http://localhost/api/v1/ids/concatenation
```

## Load Testing

Test the load balancing and auto-scaling:

```bash
java ConcurrentTester.java
```

### K8s Structure

┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│    ConfigMap    │───▶│   Deployment    │◄───│      HPA        │
│  (Config Data)  │    │   (Pod Mgmt)    │    │  (Auto Scaler)  │
└─────────────────┘    └─────────────────┘    └─────────────────┘
                                │
                                ▼
                       ┌─────────────────┐    ┌─────────────────┐
                       │      Pods       │◄───│    Service      │
                       │ (App Instances) │    │ (Load Balancer) │
                       └─────────────────┘    └─────────────────┘
                                                       │
                                                       ▼
                                              ┌─────────────────┐
                                              │     Ingress     │
                                              │ (External Access)│
                                              └─────────────────┘

## Contributing

1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Add tests
5. Submit a pull request

## License

This project is licensed under the MIT License.
