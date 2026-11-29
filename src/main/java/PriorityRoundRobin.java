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

// =============================
// Main
// =============================

//Class to implement Priority Round Robin
public class PriorityRoundRobin {
	// Main function for defining process and running the ganttChart
	public static void main(String[] args) {
		// Hard-code processes by defining the process types and start times
		Process[] processes = {
				/*new PA(1),
				new PB(2)*/
				new P(1,19),
				new P(2,16),
				new P(3,27),
				new P(4,13),
				new P(5,10),
				new P(6,26),
				new P(7,19)
		};
		int[] processStartTimes = {
				/*0,
				0*/
				0,
				5,
				15,
				35,
				50,
				65,
				94
		};
		int[][] ioInterrupts = {
				{18, 18},
				{43, 22},
				{72, 25},
				{104, 14}
		};
		ganttChart(processes, processStartTimes, ioInterrupts);
		}

	// Records
	public record ProcessTimes(Process[] processes, int[] processStartTimes) {}
	
	// Produce a Gantt Chart from a list of processes and their start times
	static void ganttChart(Process[] processes, int[] processStartTimes, int[][] ioInterrupts) {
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
		ProcessQueue BlockedQueue = new ProcessQueue();
		ProcessQueue ExitQueue = new ProcessQueue();
		Process RunningProcess = null;
		
		int processNum = 100;
		
		// Store all processes so their signal counts can be printed
		Process[] allProcesses = new Process[processNum];
		
		// Store process analytics data
		int[] processFirstRunTimes = new int[processNum];
		int[] processExitTimes = new int[processNum];
		int[] processIOTimes = new int[processNum];
		int[] processWaitingTimes = new int[processNum];
		int[] processResponseTimes = new int[processNum];
		int[] processTurnAroundTimes = new int[processNum];

		// Store Gantt Chart segments
		GanttSegment[] ganttSegments = new GanttSegment[processNum*2];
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
		
		// Insert processes into queues at their arrival time for the start time
		for (int i = 0; i < processes.length; i++) {
			if (processStartTimes[i] == 0) {
				ReadyQueue.enqueue(processes[i]);
				arrivedCount++;
			}
		}
		
		// Unblock processes if any at start into ready queue at their unblock time
		BlockedQueue.unblock(0, ReadyQueue);
		
		// --- PROCESSING ---
		
		// Processing of processes
		while (arrivedCount < processes.length ||
				ReadyQueue.size() != 0 ||
				RunningProcess != null ||
				BlockedQueue.size() != 0) {
			
			// Dispatch next highest priority process if CPU is idle
			while (RunningProcess == null && ReadyQueue.size() != 0) {
				RunningProcess = ReadyQueue.firstMax();
				currTimeSlice = 0;
				
				// Check if process is null or completed
				if (RunningProcess != null && RunningProcess.getBurst() == 0) {
					// Dequeue process and set to null
					ganttSegments[ganttCount] = new GanttSegment(RunningProcess, time, time);
					processExitTimes[RunningProcess.getProcessID()-1] = time;
					ExitQueue.enqueue(RunningProcess);
					ganttCount++;
					RunningProcess = null;
					currTimeSlice = 0;
					
				}
			}
			
			// Deliver signal at start of tick every third tick, not counting t = 0
			if (RunningProcess != null &&
					time != 0 &&
					time % signalInterval == 0) {
				RunningProcess.signal();
			}
				
			// Execute 1 tick
			if (RunningProcess != null) {
				// Decrease burst and check if a new process should be forked
				if (RunningProcess.getBurst() == RunningProcess.getBurstInit()) {
					processFirstRunTimes[RunningProcess.getProcessID()-1] = time;
				}
				if (RunningProcess.decreaseBurst()) {
					processCount++;
					Process newProcess = RunningProcess.fork(processCount);
					if (newProcess != null) {
						ReadyQueue.enqueue(newProcess);
						allProcesses[processCount - 1] = newProcess;
					}
				}
				currTimeSlice++;
				// If current running process is the process of the last added Gantt segment, and end time is not exceeded
				// postpone Gantt segment end time
				if (ganttCount > 0 &&
						ganttSegments[ganttCount - 1].getProcess().getProcessID() == RunningProcess.getProcessID() &&
						ganttSegments[ganttCount - 1].getEndTime() == time &&
						currTimeSlice != 1) {
					ganttSegments[ganttCount - 1].setEndTime(time + 1);
				}
				// Else, start a new segment
				else {
					ganttSegments[ganttCount] = new GanttSegment(RunningProcess, time, time + 1);
					ganttCount++;
				}
			}
			// Increment Time
			time++;
			
			// Check if there is an upcoming I/O interrupt
			for (int i = 0; i < ioInterrupts.length; i++) {
				// If I/O interrupt time matches current time
				if (time == ioInterrupts[i][0]) {
					// Set unblock time, and block current running process
					processIOTimes[RunningProcess.getProcessID()-1] += ioInterrupts[i][1];
					RunningProcess.setUnblockTime(time+ioInterrupts[i][1]);
					BlockedQueue.enqueue(RunningProcess);
					RunningProcess = null;
				}
			}
			
			// Insert processes into queues at their arrival time
			for (int i = 0; i < processes.length; i++) {
				if (processStartTimes[i] == time) {
					ReadyQueue.enqueue(processes[i]);
					arrivedCount++;
				}
			}
			
			// Unblock processes into ready queue at their unblock time
			BlockedQueue.unblock(time, ReadyQueue);
			
			// Check if process is null or completed
			if (RunningProcess != null && RunningProcess.getBurst() == 0) {
				// Dequeue process and set to null

				processExitTimes[RunningProcess.getProcessID()-1] = time;
				ExitQueue.enqueue(RunningProcess);
				RunningProcess = null;
				currTimeSlice = 0;
			}
			// Check time quantum expiration
			else if (RunningProcess != null && currTimeSlice == timeQuantum) {
				// If a higher priority process is waiting
				if (ReadyQueue.hasHigherPriority(RunningProcess.getPriority())) {
					// Put the current process at the front of the queue
					ReadyQueue.enqueueFront(RunningProcess);
					RunningProcess = null;
					currTimeSlice = 0;
				}
				// If a same priority process is waiting
				else if (ReadyQueue.hasSamePriority(RunningProcess.getPriority())) {
					// Apply Round Robin by moving current process to the back
					ReadyQueue.enqueue(RunningProcess);
					RunningProcess = null;
					currTimeSlice = 0;
				}
				// If only lower priority processes are waiting
				else {
					// Continue running the current process
					currTimeSlice = 0;
				}
			}
		}
		
		// --- PRINTING ---
		
		// Print Gantt Chart
		System.out.println("GANTT CHART");
		for (int i = 0; i < ganttCount; i++) {
			GanttSegment segment = ganttSegments[i];
			System.out.printf("[%-3d- %-2d] P%-3d(%s)%n",
					segment.getStartTime(),
					segment.getEndTime(),
					segment.getProcess().getProcessID(),
					segment.getProcess().getClass().getSimpleName());
		}
		
		// Print Process Analysis Times
		System.out.println("\nPROCESS ANALYSIS TIMES");
		System.out.println("PID | Waiting Time | Response Time | Turn-Around Time");
		for (int i = 0; i < processCount; i++) {
			Process tempProcess = allProcesses[i];
			processResponseTimes[i] = processFirstRunTimes[i] - processStartTimes[i];
			processTurnAroundTimes[i] = processExitTimes[i] - processStartTimes[i];
			processWaitingTimes[i] = processTurnAroundTimes[i] - tempProcess.getBurstInit() - processIOTimes[i];
			
			System.out.printf("P%-3d| %-13d| %-14d| %d%n", 
					tempProcess.getProcessID(),
					processWaitingTimes[i],
					processResponseTimes[i],
					processTurnAroundTimes[i]);
		}
		
		/*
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
		*/
	}
}


// ===============================
// Process Classes
// ===============================

// Class to implement for Specific Processes
abstract class Process {
	// Variable Declaration
	private final int processID;
	private final int priority;
	private final int burstInit;
	private int burst;
	// Variable Initialization
	private int signalCount= 0;
	private int unblockTime = 0;
    
	// Process Constructor
	Process(int processID, int priority, int burst) {
		this.processID = processID;
		this.priority = priority;
		this.burstInit = burst;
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
		protected int getBurstInit() {
			return this.burstInit;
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
	
	// Return this Process' Unblock Time
	protected int getUnblockTime() {
		return this.unblockTime;
	}
	
	// Set this Process' Unblock Time
	protected void setUnblockTime(int unblockTime) {
		this.unblockTime = unblockTime;
	}
	
	// Abstract process to fork new processes
	protected abstract Process fork(int processID);
	
	// Process to print Process Data
	protected void printProcess() {
		System.out.printf("%d, %s, %d, %d, %d%n",
				this.processID,
				this.getClass().getSimpleName(),
				this.priority,
				this.burst,
				this.getSignalCount());
	}
}

// Process Type P (Customizable ProcessID and Burst
class P extends Process {
    // ProcessP Constructor with priority 0
	P(int processID, int burst) {
		super(processID, 0, burst);
	}

	// Return no forked processes
	@Override
	protected Process fork(int processID) {
		return null;
	}
}

// Process Type C
class PC extends Process {
	// ProcessC Constructor with priority 1 and burst time of 5
	PC(int processID) {
		super(processID, 1, 5);
	}
	
	// Return no forked processes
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

// ==============================
// Data Structures
// ==============================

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
	
	// --- General Queue Methods ---
	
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
	
	// --- Specific Methods ---
	
	// Check if a higher priority process is in the queue
	protected boolean hasHigherPriority(int priority) {
		// Get front node
		ProcessNode tempProcessNode = this.front;
		
		//Iterate through nodes
		while (tempProcessNode != null) {
			// If there is a node with higher priority
			if (tempProcessNode.getProcess().getPriority() < priority)
				// Return true
				return true;
			
			// Get next node
			tempProcessNode = tempProcessNode.getNext();
		}
		
		// No higher priority node found, return false
		return false;
	}
	
	// Check if a process with the same priority is in the queue
	protected boolean hasSamePriority(int priority) {
		// Get front node
		ProcessNode tempProcessNode = this.front;
		
		// Iterate through nodes
		while (tempProcessNode != null) {
			// If there is a node with the same priority
			if (tempProcessNode.getProcess().getPriority() == priority)
				// Return true
				return true;
			

			// Get next node
			tempProcessNode = tempProcessNode.getNext();
		}
		
		// No same priority node found, return false
		return false;
	}
	
	// Return the first highest priority process of the queue
	protected Process firstMax() {
		// Assign front node as max
		ProcessNode maxPriorityProcessNode = this.front;
		
		// If node is not null
		if (maxPriorityProcessNode != null) {
			// If no next node
			if (maxPriorityProcessNode.getNext() == null) {
				this.dequeue();
				// Max node found, return the process
				return maxPriorityProcessNode.getProcess();
			}
			
			// Process node last process node assigned to front, and node prior to the max priority node is saved as null
			ProcessNode maxPriorityPrevProcessNode = null;
			ProcessNode lastProcessNode = this.front;
			
			// Iterate through last process nodes
			while (lastProcessNode.getNext() != null) {
				// If last process node next node priority is higher than max
				if (lastProcessNode.getNext().getProcess().getPriority()
						< maxPriorityProcessNode.getProcess().getPriority()) {
					// Save previous and current node as max previous and max respectively
					maxPriorityPrevProcessNode = lastProcessNode;
					maxPriorityProcessNode = lastProcessNode.getNext();
				}
				
				// Go to next node
				lastProcessNode = lastProcessNode.getNext();
			}
			
			// If max node is the first node
			if (maxPriorityPrevProcessNode == null) {
				// Dequeue node
				this.dequeue();
			}
			// Else if max node is last node
			else if (maxPriorityProcessNode.getNext() == null) {
				// remove node from the end, and decease size
				maxPriorityPrevProcessNode.setNext(null);
				this.rear = maxPriorityPrevProcessNode;
				this.length--;
			}
			// Else if max node is in the middle of the list
			else {
				// Set max previous node's next to max nodes next
				maxPriorityPrevProcessNode.setNext(maxPriorityProcessNode.getNext());
				this.length--;
			}
			
			// Return max nodes' process
			return maxPriorityProcessNode.getProcess();
		}
		
		// No max found, return null
		return null;
	}
	
	// Remove all processes from blocked queue that are ready and enqueue into ready queue
	protected void unblock(int time, ProcessQueue ReadyQueue) {
		
		// While front is not null and front process unblock time is current time
		while (this.front != null && this.front.getProcess().getUnblockTime() <= time) {
			// Enqueue Process into ready queue and dequeue from blocked process
			ReadyQueue.enqueue(this.front.getProcess());
			this.dequeue();
		}

		// Front node is last node
		ProcessNode lastProcessNode = this.front;
		// If last node is null, return
		if (lastProcessNode == null) {
			return;
		}
		
		// While current node is not null
		while (lastProcessNode.getNext() != null) {
			// If current process should be unblocked
			if (lastProcessNode.getNext().getProcess().getUnblockTime() <= time) {
				// Enqueue current node's process
				ReadyQueue.enqueue(lastProcessNode.getNext().getProcess());
				
				// If current node is last node
				if (lastProcessNode.getNext().getNext() == null) {
					// remove node from the end
					lastProcessNode.setNext(null);
					this.rear = lastProcessNode;
				}
				// Else if current node is in the middle of the list
				else {
					// Set last node's next to current nodes next
					lastProcessNode.setNext(lastProcessNode.getNext().getNext());
				}

				// Decrease size
				this.length--;
			}
			// If current process should not be unblocked
			else {
				// Get next node
				lastProcessNode = lastProcessNode.getNext();
			}
			
		}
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
	
	// GanttSegment Constructor
	GanttSegment(Process process, int startTime, int endTime) {
		this.process = process;
		this.startTime = startTime;
		this.endTime = endTime;
	}
	
	// Return this segment's process
	protected Process getProcess() {
		return this.process;
	}

	// Return this segment's start time
	protected int getStartTime() {
		return this.startTime;
	}

	// Return this segment's end time
	protected int getEndTime() {
		return this.endTime;
	}
	
	// Set this segment's end time
	protected void setEndTime(int endTime) {
		this.endTime = endTime;
	}
}