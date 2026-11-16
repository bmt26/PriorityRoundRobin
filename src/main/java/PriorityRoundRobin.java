package main.java;
/*
Assume that PA, PB, and PC are three distinguished programs.
Assume that processes executing PA have a priority of 2,
processes executing PB have a priority of 3 and processes
executing PC have a priority of 1. In order to complete
their execution, PA needs 10 ticks, PB needs 7 ticks and PC
needs 5 ticks. Assume that processes running PA and PB will
fork a new process every 3 ticks of execution. The process
running PA forks new processes which execute PB while the
process running forks new processes which execute PC. Assume
that 2 processes P1 and P2 have arrived at t=0. P1 and P2
are going to execute programs PA and PB respectively.
Furthermore, there is some hardware failure in this computer
system that generates periodic signals and sends them to the
currently running process every 3 ticks. The first signal
arrives at time t=3. Implement this scenario illustrating
the scheduling of these processes if a priority with a
round-robin scheduling algorithm is used. Assume that a time
quantum of 4 is used. Also assume that a smaller priority
number means a higher priority.
*/

//Class to implement Priority Round Robin
public class PriorityRoundRobin {
 public static void main(String[] args) {

     // Hardcoded processes defining the process types and start times
     Process[] processes = {
         new PA(1),
         new PB(2)
     };
     int[] processStartTimes = {
         0,
         0
     };
     ganttChart(processes, processStartTimes);
 }

 // Records
 public record ProcessTimes(Process[] processes, int[] processStartTimes) {}

 // Produce a Gantt Chart from a list of processes and their start times
 static void ganttChart(Process[] processes, int[] processStartTimes) {

     // Error checking if process list and process start time list mismatch
     if (processes.length != processStartTimes.length) {
         System.err.println("Error: list of processes and list process start times are of different length");
         return;
     }

     // Return if process list is empty
     if (processes.length == 0) {
         System.out.println("Empty process list");
         return;
     }

     // Create Queues
     ProcessQueue ReadyQueue = new ProcessQueue();
     ProcessQueue ExitQueue = new ProcessQueue();
     Process RunningProcess = null;

     // Store all processes so their signal counts can be printed
     Process[] allProcesses = new Process[100];

     // Store Gantt Chart segments
     GanttSegment[] ganttSegments = new GanttSegment[200];
     int ganttCount = 0;
     int time = 0;
     int timeQuantum = 4;
     int currTimeSlice = 0;
     int processCount = processes.length;
     int arrivedCount = 0;
     int signalInterval = 3;

     // Store initial processes
     for (int i = 0; i < processes.length; i++)
         allProcesses[i] = processes[i];
     while (arrivedCount < processes.length ||
             ReadyQueue.size() != 0 ||
             RunningProcess != null) {

         // Insert processes into queues at their arrival time
         for (int i = 0; i < processes.length; i++) {
             if (processStartTimes[i] == time) {
                 ReadyQueue.enqueue(processes[i]);
                 arrivedCount++;
             }
         }

         // Dispatch next highest priority process if CPU is idle
         if (RunningProcess == null && ReadyQueue.size() != 0) {
             RunningProcess = ReadyQueue.firstMax();
             currTimeSlice = 0;
         }

         // Deliver signal at start of tick (t = 3, 6, 9...)
         if (RunningProcess != null &&
                 time != 0 &&
                 time % signalInterval == 0) {
             RunningProcess.signal();
         }

         // Execute 1 tick
         if (RunningProcess != null) {
             // Decrease burst and check if a new process should be forked
             if (RunningProcess.decreaseBurst()) {
                 processCount++;
                 Process newProcess = RunningProcess.fork(processCount);
                 if (newProcess != null) {
                     ReadyQueue.enqueue(newProcess);
                     allProcesses[processCount - 1] = newProcess;
                 }
             }
             currTimeSlice++;
             // Add this tick to the Gantt Chart
             // Start a new segment at the beginning of each time slice
             if (ganttCount > 0 &&
                     ganttSegments[ganttCount - 1].getProcess().getProcessID()
                             == RunningProcess.getProcessID() &&
                     ganttSegments[ganttCount - 1].getEndTime() == time &&
                     currTimeSlice != 1) {
                 ganttSegments[ganttCount - 1].setEndTime(time + 1);
             }
             else {
                 ganttSegments[ganttCount] =
                         new GanttSegment(RunningProcess, time, time + 1);
                 ganttCount++;
             }
         }
         time++;

         // Check process completion
         if (RunningProcess != null && RunningProcess.getBurst() == 0) {
             ExitQueue.enqueue(RunningProcess);
             RunningProcess = null;
             currTimeSlice = 0;
         }

         // Check time quantum expiration
         else if (RunningProcess != null && currTimeSlice == timeQuantum) {
             // If a higher priority process is waiting,
             // put the current process at the front of the queue.
             if (ReadyQueue.hasHigherPriority(RunningProcess.getPriority())) {
                 ReadyQueue.enqueueFront(RunningProcess);
                 RunningProcess = null;
                 currTimeSlice = 0;
             }
             // If a same priority process is waiting,
             // apply Round Robin by moving current process to the back.
             else if (ReadyQueue.hasSamePriority(RunningProcess.getPriority())) {
                 ReadyQueue.enqueue(RunningProcess);
                 RunningProcess = null;
                 currTimeSlice = 0;
             }
             // If only lower priority processes are waiting,
             // continue running the current process.
             else {
                 currTimeSlice = 0;
             }
         }
     }

     // Print Gantt Chart
     System.out.println("GANTT CHART");
     for (int i = 0; i < ganttCount; i++) {
         GanttSegment segment = ganttSegments[i];
         System.out.printf("[%-3d- %-2d] P%-3d(%s)%n", segment.getStartTime(),
                 segment.getEndTime(),
                 segment.getProcess().getProcessID(),
                 segment.getProcess().getClass().getSimpleName());
     }

     // Print Signal Counts
     System.out.println("\nSIGNAL COUNTS");
     System.out.println("PID    Type       Signals");
     int totalSignals = 0;
     for (int i = 0; i < processCount; i++) {
         Process tempProcess = allProcesses[i];
         System.out.printf("P%-5d %-10s %d%n",
                 tempProcess.getProcessID(),
                 tempProcess.getClass().getSimpleName(),
                 tempProcess.getSignalCount());
         totalSignals += tempProcess.getSignalCount();
     }
     System.out.println("\nTotal signals: " + totalSignals);
     System.out.println("Total execution time: " + time);
     System.out.println("Total processes created: " + processCount);
 }

}

// Class to implement for Specific Processes
abstract class Process {
    // Variable Declaration
    private final int processID;
    private final int priority;
    private int burst;
    // Variable Initialization
    private int signalCount= 0;

    // Process Constructor
    Process(int processID, int priority, int burst) {
        this.processID = processID;
        this.priority = priority;
        this.burst = burst;
    }

    // Return this Process' ProcessID
    protected int getProcessID() {
        return this.processID;
    }

    // Return this Process' Priority
    protected int getPriority() {
        return this.priority;
    }

    // Return this Process' Remaining Burst
    protected int getBurst() {
        return this.burst;
    }

    // Decrease this Process' Burst
    protected boolean decreaseBurst() {
        this.burst--;
        return false;
    }

    // Return this Process' Current Signal Count
    protected int getSignalCount() {
        return this.signalCount;
    }

    // Signal this Process, Incrementing signalCount by 1
    protected void signal() {
        this.signalCount++;
    }
    protected abstract Process fork(int processID);

    protected void printProcess() {
        System.out.printf("%d, %s, %d, %d, %d%n",
                this.processID,
                this.getClass().getSimpleName(),
                this.priority,
                this.burst,
                this.getSignalCount());
    }
}

// Process Type C
class PC extends Process {

    // ProcessC Constructor with priority 1 and burst time of 5
    PC(int processID) {
        super(processID, 1, 5);
    }

    @Override
    protected Process fork(int processID) {
        return null;
    }
}

// Process Type B
class PB extends Process {
    private final int forkInterval = 3;
    private int elapsedSec = 0;

    // ProcessB Constructor with priority 3 and burst time of 7
    PB(int processID) {
        super(processID, 3, 7);
    }

    // Decrease this Process' Burst
    @Override
    protected boolean decreaseBurst() {
        super.decreaseBurst();
        this.elapsedSec++;
        return elapsedSec % forkInterval == 0;
    }

    // Return a new forked process C
    @Override
    protected Process fork(int processID) {
        return new PC(processID);
    }
}

// Process Type A
class PA extends Process {
    private final int forkInterval = 3;
    private int elapsedSec = 0;

    // ProcessA Constructor with priority 2 and burst time of 10
    PA(int processID) {
        super(processID, 2, 10);
    }

    // Decrease this Process' Burst
    @Override
    protected boolean decreaseBurst() {
        super.decreaseBurst();
        this.elapsedSec++;
        return elapsedSec % forkInterval == 0;
    }

    // Return a new forked process B
    @Override
    protected Process fork(int processID) {
        return new PB(processID);
    }
}

// Node Class for queue
class ProcessNode {
    private Process process;
    private ProcessNode next;

    // Node Constructor
    ProcessNode(Process process) {
        this.process = process;
        this.next = null;
    }

    // Get this ProcessNodes' Process
    protected Process getProcess() {
        return this.process;
    }

    // Set this ProcessNodes' Process
    protected void setProcess(Process process) {
        this.process = process;
    }

    // Get this ProcessNodes' next ProcessNode
    protected ProcessNode getNext() {
        return this.next;
    }

    // Set this ProcessNodes' next ProcessNode
    protected void setNext(ProcessNode next) {
        this.next = next;
    }
}

// Queue Class
class ProcessQueue {
    private ProcessNode front, rear;
    int length;

    // Queue Constructor
    ProcessQueue() {
        this.front = this.rear = null;
        this.length = 0;
    }

    // Add a node into the queue
    protected void enqueue(Process process) {
        this.length++;
        ProcessNode tempProcessNode = new ProcessNode(process);
        // If rear is null, then list is empty
        if (this.rear == null)
            this.front = tempProcessNode;
        // If rear is not null, connect previous rear
        else
            this.rear.setNext(tempProcessNode);
        // Set the rear to the enqueued node
        this.rear = tempProcessNode;
    }

    // Add a node to the front of the queue
    protected void enqueueFront(Process process) {
        ProcessNode tempProcessNode = new ProcessNode(process);
        // If queue is empty, set rear as well
        if (this.front == null)
            this.rear = tempProcessNode;
        else
            tempProcessNode.setNext(this.front);
        this.front = tempProcessNode;
        this.length++;
    }

    // Remove process from the top
    protected void dequeue() {
        // If queue is already empty, do nothing
        if (this.front == null)
            return;
        // Copy front node
        ProcessNode tempProcessNode = this.front;
        // Set front node to front's next
        this.front = this.front.getNext();
        // If queue is now empty, set rear to null
        if (this.front == null)
            this.rear = null;
        // Prevent removed node from pointing to another node
        tempProcessNode.setNext(null);
        this.length--;
    }

    // Peek on the process from the top
    protected Process peek() {
        if (this.front != null)
            return this.front.getProcess();
        return null;
    }

    // Return size of queue
    protected int size() {
        return this.length;
    }

    // Check if a higher priority process is in the queue
    protected boolean hasHigherPriority(int priority) {
        ProcessNode tempProcessNode = this.front;
        while (tempProcessNode != null) {
            if (tempProcessNode.getProcess().getPriority() < priority)
                return true;
            tempProcessNode = tempProcessNode.getNext();
        }
        return false;
    }

    // Check if a process with the same priority is in the queue
    protected boolean hasSamePriority(int priority) {
        ProcessNode tempProcessNode = this.front;
        while (tempProcessNode != null) {
            if (tempProcessNode.getProcess().getPriority() == priority)
                return true;
            tempProcessNode = tempProcessNode.getNext();
        }
        return false;
    }

    // Return the first highest priority process of the queue
    protected Process firstMax() {
        ProcessNode maxPriorityProcessNode = this.front;
        if (maxPriorityProcessNode != null) {
            if (maxPriorityProcessNode.getNext() == null) {
                this.dequeue();
                return maxPriorityProcessNode.getProcess();
            }
            ProcessNode maxPriorityPrevProcessNode = null;
            ProcessNode lastProcessNode = this.front;
            while (lastProcessNode.getNext() != null) {
                if (lastProcessNode.getNext().getProcess().getPriority()
                        < maxPriorityProcessNode.getProcess().getPriority()) {
                    maxPriorityPrevProcessNode = lastProcessNode;
                    maxPriorityProcessNode = lastProcessNode.getNext();
                }
                lastProcessNode = lastProcessNode.getNext();
            }
            if (maxPriorityPrevProcessNode == null) {
                this.dequeue();
            }
            else if (maxPriorityProcessNode.getNext() == null) {
                maxPriorityPrevProcessNode.setNext(null);
                this.rear = maxPriorityPrevProcessNode;
                this.length--;
            }
            else {
                maxPriorityPrevProcessNode.setNext(maxPriorityProcessNode.getNext());
                this.length--;
            }
            return maxPriorityProcessNode.getProcess();
        }
        return null;
    }

    // Print the processes of the queue
    protected void printQueue() {
        ProcessNode tempProcessNode = this.front;
        System.out.println("PID | Type | Priority | Burst | Signals");
        while (tempProcessNode != null) {
            Process tempProcess = tempProcessNode.getProcess();
            System.out.printf("%-4d| %-5s| %-9d| %-6d| %d%n",
                    tempProcess.getProcessID(),
                    tempProcess.getClass().getSimpleName(),
                    tempProcess.getPriority(),
                    tempProcess.getBurst(),
                    tempProcess.getSignalCount());
            tempProcessNode = tempProcessNode.getNext();
        }
    }
}

// Class to store Gantt Chart segments
class GanttSegment {
    private Process process;
    private int startTime;
    private int endTime;
    GanttSegment(Process process, int startTime, int endTime) {
        this.process = process;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    protected Process getProcess() {
        return this.process;
    }

    protected int getStartTime() {
        return this.startTime;
    }

    protected int getEndTime() {
        return this.endTime;
    }

    protected void setEndTime(int endTime) {
        this.endTime = endTime;
    }
}